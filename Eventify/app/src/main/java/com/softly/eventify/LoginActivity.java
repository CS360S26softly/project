package com.softly.eventify;

import android.content.Intent;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.method.LinkMovementMethod;
import android.text.style.ClickableSpan;
import android.text.style.ForegroundColorSpan;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;
import com.softly.eventify.admin.AdminSession;
import com.softly.eventify.organiser.OrganiserSession;
import com.softly.eventify.service.AuthRoleRepository;
import com.softly.eventify.service.FirestoreEventRepository;
import com.softly.eventify.service.OrganiserAuthManager;

/**
 * Single login screen shared by all three user roles.
 *
 * For the organiser role, login is handled by Firebase Auth followed by a
 * Firestore profile fetch.  Student and admin paths remain on the previous
 * mock flow until those portals are wired up.
 */
public class LoginActivity extends AppCompatActivity {

    public static final String EXTRA_ROLE     = "role";
    public static final String ROLE_STUDENT   = "student";
    public static final String ROLE_ORGANISER = "organiser";
    public static final String ROLE_ADMIN     = "admin";

    private String currentRole;

    private TextInputLayout   tilEmail, tilPassword;
    private TextInputEditText etEmail, etPassword;
    private View              btnSignIn;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        currentRole = getIntent().getStringExtra(EXTRA_ROLE);
        if (currentRole == null) currentRole = ROLE_STUDENT;

        tilEmail    = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);
        etEmail     = findViewById(R.id.etEmail);
        etPassword  = findViewById(R.id.etPassword);
        btnSignIn   = findViewById(R.id.btnSignIn);
        TextView tvForgotPassword = findViewById(R.id.tvForgotPassword);

        applyRoleUI();

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        btnSignIn.setOnClickListener(v -> attemptLogin());
        tvForgotPassword.setOnClickListener(v -> handleForgotPassword());

        if (ROLE_STUDENT.equals(currentRole)) {
            setupCreateAccountLink();
        }
    }

    private void handleForgotPassword() {
        String email = text(etEmail);
        if (TextUtils.isEmpty(email)) {
            tilEmail.setError("Please enter your registered email address to reset your password");
            return;
        } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError("Enter a valid email address");
            return;
        }

        tilEmail.setError(null);
        OrganiserAuthManager.getInstance().sendPasswordReset(email, new OrganiserAuthManager.AuthCallback() {
            @Override
            public void onSuccess() {
                Toast.makeText(LoginActivity.this, "If an account exists, a password reset email was sent.", Toast.LENGTH_LONG).show();
            }

            @Override
            public void onFailure(String message) {
                tilEmail.setError("Failed to send reset email: " + message);
            }
        });
    }

    private void setupCreateAccountLink() {
        TextView tv   = findViewById(R.id.tvCreateAccount);
        String   full = getString(R.string.login_no_account);
        String plain  = android.text.Html.fromHtml(full, android.text.Html.FROM_HTML_MODE_LEGACY).toString();
        String link   = "Sign up";

        SpannableString span = new SpannableString(plain);
        int start = plain.indexOf(link);
        int end   = start + link.length();

        span.setSpan(new ForegroundColorSpan(
                ContextCompat.getColor(this, R.color.secondary_color)),
                start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        span.setSpan(new ClickableSpan() {
            @Override
            public void onClick(@NonNull View widget) {
                startActivity(new Intent(LoginActivity.this,
                        com.softly.eventify.student.RegisterActivity.class));
            }
        }, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

        tv.setText(span);
        tv.setMovementMethod(LinkMovementMethod.getInstance());
        tv.setHighlightColor(android.graphics.Color.TRANSPARENT);
        tv.setVisibility(View.VISIBLE);
    }

    private void applyRoleUI() {
        ImageView icon     = findViewById(R.id.ivLoginRoleIcon);
        TextView  title    = findViewById(R.id.tvLoginTitle);
        TextView  subtitle = findViewById(R.id.tvLoginSubtitle);

        switch (currentRole) {
            case ROLE_STUDENT:
                icon.setImageResource(R.drawable.ic_school);
                title.setText(R.string.login_title_student);
                subtitle.setText(R.string.login_subtitle_student);
                break;
            case ROLE_ADMIN:
                icon.setImageResource(R.drawable.ic_shield);
                title.setText(R.string.login_title_admin);
                subtitle.setText(R.string.login_subtitle_admin);
                break;
            case ROLE_ORGANISER:
            default:
                icon.setImageResource(R.drawable.ic_campaign);
                title.setText(R.string.login_title_organiser);
                subtitle.setText(R.string.login_subtitle_organiser);
                break;
        }
    }

    private void attemptLogin() {
        String  email    = text(etEmail);
        String  password = text(etPassword);
        boolean valid    = true;

        if (TextUtils.isEmpty(email)) {
            tilEmail.setError("Email is required");
            valid = false;
        } else if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            tilEmail.setError("Enter a valid email address");
            valid = false;
        } else {
            tilEmail.setError(null);
        }

        if (TextUtils.isEmpty(password)) {
            tilPassword.setError("Password is required");
            valid = false;
        } else {
            tilPassword.setError(null);
        }

        if (!valid) return;

        if (ROLE_ORGANISER.equals(currentRole)) {
            attemptOrganiserLogin(email, password);
        } else if (ROLE_ADMIN.equals(currentRole)) {
            attemptAdminLogin(email, password);
        } else {
            launchPortal();
        }
    }

    private void attemptOrganiserLogin(String email, String password) {
        setLoading(true);
        OrganiserAuthManager.getInstance().signIn(email, password, new OrganiserAuthManager.AuthCallback() {
            @Override
            public void onSuccess() {
                String uid = OrganiserAuthManager.getInstance().getCurrentUser().getUid();
                AuthRoleRepository.getInstance().resolveRole(uid, new AuthRoleRepository.RoleCallback() {
                    @Override
                    public void onSuccess(String role) {
                        if (!AuthRoleRepository.ROLE_ORGANISER.equals(role)) {
                            rejectRoleMismatch();
                            return;
                        }

                        FirestoreEventRepository.getInstance()
                                .fetchOrCreateOrganiserProfile(uid, email,
                                        new FirestoreEventRepository.OnProfileLoadedCallback() {
                                            @Override
                                            public void onSuccess(String username, String department) {
                                                OrganiserSession.getInstance()
                                                        .set(uid, email, username, department);
                                                AuthRoleRepository.getInstance()
                                                        .saveRole(uid, AuthRoleRepository.ROLE_ORGANISER);
                                                setLoading(false);
                                                launchPortal();
                                            }

                                            @Override
                                            public void onFailure(String message) {
                                                OrganiserSession.getInstance()
                                                        .set(uid, email, fallbackName(email), "CCA");
                                                AuthRoleRepository.getInstance()
                                                        .saveRole(uid, AuthRoleRepository.ROLE_ORGANISER);
                                                setLoading(false);
                                                launchPortal();
                                            }
                                        });
                    }

                    @Override
                    public void onFailure(String message) {
                        rejectRoleMismatch();
                    }
                });
            }

            @Override
            public void onFailure(String message) {
                setLoading(false);
                if (message.startsWith("No account found")) {
                    tilEmail.setError(message);
                } else {
                    tilPassword.setError(message);
                }
            }
        });
    }

    private void attemptAdminLogin(String email, String password) {
        setLoading(true);
        OrganiserAuthManager.getInstance().signIn(email, password, new OrganiserAuthManager.AuthCallback() {
            @Override
            public void onSuccess() {
                String uid = OrganiserAuthManager.getInstance().getCurrentUser().getUid();
                AuthRoleRepository.getInstance().resolveRole(uid, new AuthRoleRepository.RoleCallback() {
                    @Override
                    public void onSuccess(String role) {
                        if (!AuthRoleRepository.ROLE_ADMIN.equals(role)) {
                            rejectRoleMismatch();
                            return;
                        }

                        FirestoreEventRepository.getInstance()
                                .fetchOrCreateAdminProfile(uid, email,
                                        new FirestoreEventRepository.OnProfileLoadedCallback() {
                                            @Override
                                            public void onSuccess(String name, String department) {
                                                AdminSession.getInstance()
                                                        .set(uid, email, name, department);
                                                AuthRoleRepository.getInstance()
                                                        .saveRole(uid, AuthRoleRepository.ROLE_ADMIN);
                                                setLoading(false);
                                                launchPortal();
                                            }

                                            @Override
                                            public void onFailure(String message) {
                                                AdminSession.getInstance()
                                                        .set(uid, email, fallbackName(email), "CCA");
                                                AuthRoleRepository.getInstance()
                                                        .saveRole(uid, AuthRoleRepository.ROLE_ADMIN);
                                                setLoading(false);
                                                launchPortal();
                                            }
                                        });
                    }

                    @Override
                    public void onFailure(String message) {
                        rejectRoleMismatch();
                    }
                });
            }

            @Override
            public void onFailure(String message) {
                setLoading(false);
                if (message.startsWith("No account found")) {
                    tilEmail.setError(message);
                } else {
                    tilPassword.setError(message);
                }
            }
        });
    }

    private void rejectRoleMismatch() {
        OrganiserAuthManager.getInstance().signOut();
        OrganiserSession.getInstance().clear();
        AdminSession.getInstance().clear();
        setLoading(false);
        tilPassword.setError("This account is not authorised for this portal.");
    }

    private void setLoading(boolean loading) {
        btnSignIn.setEnabled(!loading);
        etEmail.setEnabled(!loading);
        etPassword.setEnabled(!loading);
    }

    private void launchPortal() {
        Class<?> destination;
        switch (currentRole) {
            case ROLE_STUDENT:
                destination = com.softly.eventify.student.MainActivity.class;
                break;
            case ROLE_ADMIN:
                destination = com.softly.eventify.admin.MainActivity.class;
                break;
            case ROLE_ORGANISER:
            default:
                destination = com.softly.eventify.organiser.MainActivity.class;
                break;
        }
        startActivity(new Intent(this, destination));
        finish();
    }

    private String text(TextInputEditText et) {
        return et.getText() != null ? et.getText().toString().trim() : "";
    }

    private String fallbackName(String email) {
        if (email == null || email.isEmpty()) return "User";
        int at = email.indexOf("@");
        return at > 0 ? email.substring(0, at) : email;
    }
}
