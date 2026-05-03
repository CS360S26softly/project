package com.softly.eventify.auth;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Mock;
import org.mockito.junit.MockitoJUnitRunner;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

/**
 * Tests the email-verification gate that sits between a successful Firebase
 * Auth sign-in and access to the main dashboard.
 *
 * Design under test:
 *   After FirebaseAuth.signInWithEmailAndPassword() succeeds the app checks
 *   FirebaseUser.isEmailVerified(). If false, the user is signed out and shown
 *   an error; if true, the session is populated and the user proceeds.
 *
 * These tests exercise that branching logic independently of Firebase network
 * calls by simulating the isEmailVerified() result.
 */
@RunWith(MockitoJUnitRunner.class)
public class MfaVerificationLogicTest {

    /**
     * Minimal stand-in for the verification gate so the logic can be unit-tested
     * without a real FirebaseUser or Activity.
     */
    static class EmailVerificationGate {
        private String lastError;
        private boolean sessionPopulated;

        /**
         * @param isVerified simulates FirebaseUser.isEmailVerified()
         */
        public void handleSignInResult(boolean isVerified) {
            if (isVerified) {
                sessionPopulated = true;
                lastError = null;
            } else {
                sessionPopulated = false;
                lastError = "Please verify your email before logging in.";
            }
        }

        public boolean isSessionPopulated() { return sessionPopulated; }
        public String getLastError()        { return lastError; }
    }

    private EmailVerificationGate gate;

    @Before
    public void setUp() {
        gate = new EmailVerificationGate();
    }

    // ── Verified user ─────────────────────────────────────────────────────────

    @Test
    public void verifiedUser_sessionIsPopulated() {
        gate.handleSignInResult(true);
        assertTrue("Verified user should have an active session",
                gate.isSessionPopulated());
    }

    @Test
    public void verifiedUser_noErrorShown() {
        gate.handleSignInResult(true);
        assertNull("Verified user should see no error", gate.getLastError());
    }

    // ── Unverified user ───────────────────────────────────────────────────────

    @Test
    public void unverifiedUser_sessionIsNotPopulated() {
        gate.handleSignInResult(false);
        assertFalse("Unverified user must not receive an active session",
                gate.isSessionPopulated());
    }

    @Test
    public void unverifiedUser_errorMessageIsNotNull() {
        gate.handleSignInResult(false);
        assertNotNull("Unverified user must see an error message",
                gate.getLastError());
    }

    @Test
    public void unverifiedUser_errorMessageMentionsVerification() {
        gate.handleSignInResult(false);
        String error = gate.getLastError();
        assertTrue("Error should instruct the user to verify their email",
                error.toLowerCase().contains("verify"));
    }

    // ── State isolation ───────────────────────────────────────────────────────

    @Test
    public void unverifiedThenVerified_sessionBecomesPopulated() {
        gate.handleSignInResult(false);
        assertFalse(gate.isSessionPopulated());

        // Simulate user clicks the verification link and logs in again.
        gate.handleSignInResult(true);
        assertTrue("After verification the session should be active",
                gate.isSessionPopulated());
        assertNull("After verification there should be no error",
                gate.getLastError());
    }

    @Test
    public void verifiedThenUnverified_sessionCleared() {
        // Edge-case: verified session exists but a second call with
        // unverified=false (e.g. admin revokes) clears the session.
        gate.handleSignInResult(true);
        assertTrue(gate.isSessionPopulated());

        gate.handleSignInResult(false);
        assertFalse(gate.isSessionPopulated());
    }

    // ── Error message content (planned UX wording) ────────────────────────────

    @Test
    public void unverifiedUser_errorDoesNotSayUserNotFound() {
        // The app currently shows "invalid email or password" for all failures.
        // This test documents the REQUIRED new behaviour: unverified accounts
        // should get a distinct message, not the generic one.
        gate.handleSignInResult(false);
        String error = gate.getLastError();
        assertFalse("Unverified-user error must not say 'invalid email or password'",
                error.toLowerCase().contains("invalid email or password"));
    }
}
