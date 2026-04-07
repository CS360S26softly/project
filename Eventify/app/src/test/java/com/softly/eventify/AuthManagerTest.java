package com.softly.eventify;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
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
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.softly.eventify.service.FirestoreEventRepository;
import com.softly.eventify.service.OrganiserAuthManager;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.concurrent.atomic.AtomicReference;

public class AuthManagerTest {

    private MockedStatic<FirebaseAuth> firebaseAuthStaticMock;
    private MockedStatic<FirebaseFirestore> firestoreStaticMock;
    private FirebaseAuth mockAuth;
    private FirebaseFirestore mockFirestore;

    @Before
    public void setUp() throws Exception {
        mockAuth = mock(FirebaseAuth.class);
        mockFirestore = mock(FirebaseFirestore.class);

        firebaseAuthStaticMock = mockStatic(FirebaseAuth.class);
        firebaseAuthStaticMock.when(FirebaseAuth::getInstance).thenReturn(mockAuth);

        firestoreStaticMock = mockStatic(FirebaseFirestore.class);
        firestoreStaticMock.when(FirebaseFirestore::getInstance).thenReturn(mockFirestore);

        resetSingleton(OrganiserAuthManager.class, "instance");
        resetSingleton(FirestoreEventRepository.class, "instance");
    }

    @After
    public void tearDown() throws Exception {
        resetSingleton(OrganiserAuthManager.class, "instance");
        resetSingleton(FirestoreEventRepository.class, "instance");
        firebaseAuthStaticMock.close();
        firestoreStaticMock.close();
    }

    @Test
    public void organiserSignIn_success_invokesSuccessCallback() {
        @SuppressWarnings("unchecked")
        Task<AuthResult> signInTask = mock(Task.class);

        when(mockAuth.signInWithEmailAndPassword("test@lums.edu.pk", "secret123"))
                .thenReturn(signInTask);
        when(signInTask.addOnSuccessListener(any())).thenAnswer(invocation -> {
            OnSuccessListener<AuthResult> listener = invocation.getArgument(0);
            listener.onSuccess(mock(AuthResult.class));
            return signInTask;
        });
        when(signInTask.addOnFailureListener(any())).thenReturn(signInTask);

        AtomicReference<String> outcome = new AtomicReference<>();

        OrganiserAuthManager.getInstance().signIn("test@lums.edu.pk", "secret123",
                new OrganiserAuthManager.AuthCallback() {
                    @Override
                    public void onSuccess() {
                        outcome.set("success");
                    }

                    @Override
                    public void onFailure(String message) {
                        outcome.set(message);
                    }
                });

        assertEquals("success", outcome.get());
        verify(mockAuth).signInWithEmailAndPassword("test@lums.edu.pk", "secret123");
    }

    @Test
    public void organiserSignIn_failure_returnsFriendlyMessage() {
        @SuppressWarnings("unchecked")
        Task<AuthResult> signInTask = mock(Task.class);

        when(mockAuth.signInWithEmailAndPassword("test@lums.edu.pk", "wrongpass"))
                .thenReturn(signInTask);
        when(signInTask.addOnSuccessListener(any())).thenReturn(signInTask);
        when(signInTask.addOnFailureListener(any())).thenAnswer(invocation -> {
            OnFailureListener listener = invocation.getArgument(0);
            listener.onFailure(new RuntimeException("INVALID_LOGIN_CREDENTIALS"));
            return signInTask;
        });

        AtomicReference<String> failureMessage = new AtomicReference<>();

        OrganiserAuthManager.getInstance().signIn("test@lums.edu.pk", "wrongpass",
                new OrganiserAuthManager.AuthCallback() {
                    @Override
                    public void onSuccess() {
                        failureMessage.set("unexpected-success");
                    }

                    @Override
                    public void onFailure(String message) {
                        failureMessage.set(message);
                    }
                });

        assertEquals("Invalid email or password.", failureMessage.get());
    }

    @Test
    public void fetchOrCreateOrganiserProfile_existingProfile_returnsFirestoreData() throws Exception {
        com.google.firebase.firestore.CollectionReference collection = mock(com.google.firebase.firestore.CollectionReference.class);
        DocumentReference documentReference = mock(DocumentReference.class);
        @SuppressWarnings("unchecked")
        Task<DocumentSnapshot> getTask = mock(Task.class);
        DocumentSnapshot snapshot = mock(DocumentSnapshot.class);

        when(mockFirestore.collection("organisers")).thenReturn(collection);
        when(collection.document("uid-123")).thenReturn(documentReference);
        when(documentReference.get()).thenReturn(getTask);
        when(snapshot.exists()).thenReturn(true);
        when(snapshot.getString("username")).thenReturn("qa.lead");
        when(snapshot.getString("department")).thenReturn("CCA");
        when(getTask.addOnSuccessListener(any())).thenAnswer(invocation -> {
            OnSuccessListener<DocumentSnapshot> listener = invocation.getArgument(0);
            listener.onSuccess(snapshot);
            return getTask;
        });
        when(getTask.addOnFailureListener(any())).thenReturn(getTask);

        AtomicReference<String> username = new AtomicReference<>();
        AtomicReference<String> department = new AtomicReference<>();
        AtomicReference<String> failure = new AtomicReference<>();

        FirestoreEventRepository repository = newRepositoryInstance();
        repository.fetchOrCreateOrganiserProfile("uid-123", "test@lums.edu.pk",
                new FirestoreEventRepository.OnProfileLoadedCallback() {
                    @Override
                    public void onSuccess(String loadedUsername, String loadedDepartment) {
                        username.set(loadedUsername);
                        department.set(loadedDepartment);
                    }

                    @Override
                    public void onFailure(String message) {
                        failure.set(message);
                    }
                });

        assertEquals("qa.lead", username.get());
        assertEquals("CCA", department.get());
        assertNull(failure.get());
    }

    @Test
    public void fetchOrCreateOrganiserProfile_failure_forwardsMessage() throws Exception {
        com.google.firebase.firestore.CollectionReference collection = mock(com.google.firebase.firestore.CollectionReference.class);
        DocumentReference documentReference = mock(DocumentReference.class);
        @SuppressWarnings("unchecked")
        Task<DocumentSnapshot> getTask = mock(Task.class);

        when(mockFirestore.collection("organisers")).thenReturn(collection);
        when(collection.document("uid-123")).thenReturn(documentReference);
        when(documentReference.get()).thenReturn(getTask);
        when(getTask.addOnSuccessListener(any())).thenReturn(getTask);
        when(getTask.addOnFailureListener(any())).thenAnswer(invocation -> {
            OnFailureListener listener = invocation.getArgument(0);
            listener.onFailure(new RuntimeException("profile fetch failed"));
            return getTask;
        });

        AtomicReference<String> failure = new AtomicReference<>();

        FirestoreEventRepository repository = newRepositoryInstance();
        repository.fetchOrCreateOrganiserProfile("uid-123", "test@lums.edu.pk",
                new FirestoreEventRepository.OnProfileLoadedCallback() {
                    @Override
                    public void onSuccess(String username, String department) {
                        failure.set("unexpected-success");
                    }

                    @Override
                    public void onFailure(String message) {
                        failure.set(message);
                    }
                });

        assertEquals("profile fetch failed", failure.get());
    }

    private static FirestoreEventRepository newRepositoryInstance() throws Exception {
        Constructor<FirestoreEventRepository> constructor =
                FirestoreEventRepository.class.getDeclaredConstructor();
        constructor.setAccessible(true);
        return constructor.newInstance();
    }

    private static void resetSingleton(Class<?> type, String fieldName) throws Exception {
        Field field = type.getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(null, null);
    }
}
