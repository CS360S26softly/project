package com.softly.eventify.service;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.AuthResult;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.lang.reflect.Field;
import java.util.concurrent.atomic.AtomicReference;

public class OrganiserAuthManagerTest {

    private MockedStatic<FirebaseAuth> firebaseAuthStaticMock;
    private FirebaseAuth mockAuth;

    @Before
    public void setUp() throws Exception {
        mockAuth = mock(FirebaseAuth.class);
        firebaseAuthStaticMock = mockStatic(FirebaseAuth.class);
        firebaseAuthStaticMock.when(FirebaseAuth::getInstance).thenReturn(mockAuth);
        resetSingleton();
    }

    @After
    public void tearDown() throws Exception {
        resetSingleton();
        firebaseAuthStaticMock.close();
    }

    @Test
    public void isSignedIn_reflectsCurrentFirebaseUser() {
        when(mockAuth.getCurrentUser()).thenReturn(mock(FirebaseUser.class));
        assertTrue(OrganiserAuthManager.getInstance().isSignedIn());

        when(mockAuth.getCurrentUser()).thenReturn(null);
        assertFalse(OrganiserAuthManager.getInstance().isSignedIn());
    }

    @Test
    public void signIn_success_invokesSuccessCallback() {
        @SuppressWarnings("unchecked")
        Task<AuthResult> signInTask = mock(Task.class);
        when(mockAuth.signInWithEmailAndPassword("test@lums.edu.pk", "secure123"))
                .thenReturn(signInTask);
        when(signInTask.addOnSuccessListener(any())).thenAnswer(invocation -> {
            OnSuccessListener<AuthResult> listener = invocation.getArgument(0);
            listener.onSuccess(mock(AuthResult.class));
            return signInTask;
        });
        when(signInTask.addOnFailureListener(any())).thenReturn(signInTask);

        AtomicReference<String> result = new AtomicReference<>();

        OrganiserAuthManager.getInstance().signIn("test@lums.edu.pk", "secure123",
                new OrganiserAuthManager.AuthCallback() {
                    @Override
                    public void onSuccess() {
                        result.set("success");
                    }

                    @Override
                    public void onFailure(String message) {
                        result.set(message);
                    }
                });

        assertEquals("success", result.get());
    }

    @Test
    public void signIn_failure_mapsFriendlyMessage() {
        @SuppressWarnings("unchecked")
        Task<AuthResult> signInTask = mock(Task.class);
        when(mockAuth.signInWithEmailAndPassword("test@lums.edu.pk", "badpass"))
                .thenReturn(signInTask);
        when(signInTask.addOnSuccessListener(any())).thenReturn(signInTask);
        when(signInTask.addOnFailureListener(any())).thenAnswer(invocation -> {
            OnFailureListener listener = invocation.getArgument(0);
            listener.onFailure(new RuntimeException("INVALID_LOGIN_CREDENTIALS"));
            return signInTask;
        });

        AtomicReference<String> failure = new AtomicReference<>();

        OrganiserAuthManager.getInstance().signIn("test@lums.edu.pk", "badpass",
                new OrganiserAuthManager.AuthCallback() {
                    @Override
                    public void onSuccess() {
                        failure.set("unexpected-success");
                    }

                    @Override
                    public void onFailure(String message) {
                        failure.set(message);
                    }
                });

        assertEquals("Invalid email or password.", failure.get());
    }

    @Test
    public void signOut_delegatesToFirebaseAuth() {
        OrganiserAuthManager.getInstance().signOut();
        verify(mockAuth).signOut();
    }

    private void resetSingleton() throws Exception {
        Field instanceField = OrganiserAuthManager.class.getDeclaredField("instance");
        instanceField.setAccessible(true);
        instanceField.set(null, null);
    }
}
