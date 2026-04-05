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

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

/**
 * Single login screen shared by all three user roles.
 *
 * USAGE
 * Start this activity from RoleSelectActivity with EXTRA_ROLE set to one of the
 * ROLE_* constants. The screen title, subtitle, and icon will update automatically,
 * and after successful login the user will be sent to the correct portal.
 *
 * TODO (auth team): replace the mock validation in attemptLogin() with a real
 *   backend call once the authentication API is ready.
 */
public class LoginActivity extends AppCompatActivity {

    /** Intent extra key — pass one of the ROLE_* constants below. */
    public static final String EXTRA_ROLE     = "role";
    public static final String ROLE_STUDENT   = "student";
    public static final String ROLE_ORGANISER = "organiser";
    public static final String ROLE_ADMIN     = "admin";

    private String currentRole;

    private TextInputLayout   tilEmail, tilPassword;
    private TextInputEditText etEmail, etPassword;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        currentRole = getIntent().getStringExtra(EXTRA_ROLE);
        if (currentRole == null) currentRole = ROLE_STUDENT; // safe default

        tilEmail    = findViewById(R.id.tilEmail);
        tilPassword = findViewById(R.id.tilPassword);
        etEmail     = findViewById(R.id.etEmail);
        etPassword  = findViewById(R.id.etPassword);

        applyRoleUI();

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnSignIn).setOnClickListener(v -> attemptLogin());

        // Show "Don't have an account? Sign up" only for the student role
        if (ROLE_STUDENT.equals(currentRole)) {
            setupCreateAccountLink(); 
        }
    }

    /** Makes "Sign up" inside the footer prompt clickable and tinted. */
    private void setupCreateAccountLink() {
        TextView tv   = findViewById(R.id.tvCreateAccount);
        String   full = getString(R.string.login_no_account);
        // Strip HTML tags to get plain text for SpannableString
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

    /** Updates the icon, title, and subtitle to match the selected role. */
    private void applyRoleUI() {
        ImageView icon     = findViewById(R.id.ivLoginRoleIcon);
        TextView  title    = findViewById(R.id.tvLoginTitle);
        TextView  subtitle = findViewById(R.id.tvLoginSubtitle);

        switch (currentRole) {
            case ROLE_STUDENT:
                icon.setImageResource(R.drawable.ic_person);
                title.setText(R.string.login_title_student);
                subtitle.setText(R.string.login_subtitle_student);
                break;
            case ROLE_ADMIN:
                icon.setImageResource(R.drawable.ic_domain);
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

        // TODO: Replace with real authentication once the backend is connected.
        // On success, call launchPortal() with the authenticated user's role.
        launchPortal();
    }

    /** Sends the user to the correct MainActivity for their role. */
    private void launchPortal() {
        Class<?> destination;
        switch (currentRole) {
            case ROLE_STUDENT:
                destination = com.softly.eventify.student.MainActivity.class;
                break;
            // TODO: uncomment when admin portal is built
            // case ROLE_ADMIN:
            //     destination = com.softly.eventify.admin.MainActivity.class;
            //     break;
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
}
