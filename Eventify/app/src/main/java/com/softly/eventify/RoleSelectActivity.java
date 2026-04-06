package com.softly.eventify;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;


/**
 * App entry point — displays three role cards (Student, Organiser, Admin).
 * Tapping a card opens LoginActivity pre-configured for that role.
 *
 * This is the LAUNCHER activity declared in AndroidManifest.xml.
 * LoginActivity is no longer the launcher; it receives a role extra from here.
 */
public class RoleSelectActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_role_select);

        // 1. Send Students to YOUR new activity
        findViewById(R.id.cardStudent).setOnClickListener(v -> {
            startActivity(new Intent(this, StudentLoginActivity.class));
        });

        // 2. Keep Organisers going to Qasim's activity
        findViewById(R.id.cardOrganiser).setOnClickListener(v ->
                openLogin(LoginActivity.ROLE_ORGANISER));

        // 3. Keep Admins going to Qasim's activity
        findViewById(R.id.cardAdmin).setOnClickListener(v ->
                openLogin(LoginActivity.ROLE_ADMIN));

    }

    private void openLogin(String role) {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.putExtra(LoginActivity.EXTRA_ROLE, role);
        startActivity(intent);
    }
}
