package com.softly.eventify.service;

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
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.lang.reflect.Constructor;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

public class FirestoreEventRepositoryTest {

    private MockedStatic<FirebaseFirestore> firestoreStaticMock;
    private FirebaseFirestore mockFirestore;
    private CollectionReference mockEventsCollection;
    private FirestoreEventRepository repository;

    @Before
    public void setUp() throws Exception {
        mockFirestore = mock(FirebaseFirestore.class);
        mockEventsCollection = mock(CollectionReference.class);

        firestoreStaticMock = mockStatic(FirebaseFirestore.class);
        firestoreStaticMock.when(FirebaseFirestore::getInstance).thenReturn(mockFirestore);

        when(mockFirestore.collection("events")).thenReturn(mockEventsCollection);

        Constructor<FirestoreEventRepository> constructor =
                FirestoreEventRepository.class.getDeclaredConstructor();
        constructor.setAccessible(true);
        repository = constructor.newInstance();
    }

    @After
    public void tearDown() {
        firestoreStaticMock.close();
    }

    @Test
    public void createEvent_onSuccess_returnsGeneratedDocumentId() {
        Map<String, Object> data = new HashMap<>();
        data.put("title", "Tech Summit");

        @SuppressWarnings("unchecked")
        Task<DocumentReference> addTask = mock(Task.class);
        DocumentReference createdReference = mock(DocumentReference.class);

        when(mockEventsCollection.add(data)).thenReturn(addTask);
        when(createdReference.getId()).thenReturn("event-123");
        when(addTask.addOnSuccessListener(any())).thenAnswer(invocation -> {
            OnSuccessListener<DocumentReference> listener = invocation.getArgument(0);
            listener.onSuccess(createdReference);
            return addTask;
        });
        when(addTask.addOnFailureListener(any())).thenReturn(addTask);

        AtomicReference<String> successId = new AtomicReference<>();
        AtomicReference<String> failureMessage = new AtomicReference<>();

        repository.createEvent(data, new FirestoreEventRepository.OnWriteCallback() {
            @Override
            public void onSuccess(String documentId) {
                successId.set(documentId);
            }

            @Override
            public void onFailure(String message) {
                failureMessage.set(message);
            }
        });

        assertEquals("event-123", successId.get());
        assertNull(failureMessage.get());
        verify(mockEventsCollection).add(data);
    }

    @Test
    public void createEvent_onFailure_forwardsErrorMessage() {
        Map<String, Object> data = new HashMap<>();
        data.put("title", "Tech Summit");

        @SuppressWarnings("unchecked")
        Task<DocumentReference> addTask = mock(Task.class);

        when(mockEventsCollection.add(data)).thenReturn(addTask);
        when(addTask.addOnSuccessListener(any())).thenReturn(addTask);
        when(addTask.addOnFailureListener(any())).thenAnswer(invocation -> {
            OnFailureListener listener = invocation.getArgument(0);
            listener.onFailure(new RuntimeException("create failed"));
            return addTask;
        });

        AtomicReference<String> successId = new AtomicReference<>();
        AtomicReference<String> failureMessage = new AtomicReference<>();

        repository.createEvent(data, new FirestoreEventRepository.OnWriteCallback() {
            @Override
            public void onSuccess(String documentId) {
                successId.set(documentId);
            }

            @Override
            public void onFailure(String message) {
                failureMessage.set(message);
            }
        });

        assertNull(successId.get());
        assertEquals("create failed", failureMessage.get());
        verify(mockEventsCollection).add(data);
    }

    @Test
    public void updateEvent_onSuccess_returnsSameEventId() {
        String eventId = "event-456";
        Map<String, Object> updates = new HashMap<>();
        updates.put("status", "APPROVED");

        DocumentReference documentReference = mock(DocumentReference.class);
        @SuppressWarnings("unchecked")
        Task<Void> updateTask = mock(Task.class);

        when(mockEventsCollection.document(eventId)).thenReturn(documentReference);
        when(documentReference.update(updates)).thenReturn(updateTask);
        when(updateTask.addOnSuccessListener(any())).thenAnswer(invocation -> {
            OnSuccessListener<Void> listener = invocation.getArgument(0);
            listener.onSuccess(null);
            return updateTask;
        });
        when(updateTask.addOnFailureListener(any())).thenReturn(updateTask);

        AtomicReference<String> successId = new AtomicReference<>();
        AtomicReference<String> failureMessage = new AtomicReference<>();

        repository.updateEvent(eventId, updates, new FirestoreEventRepository.OnWriteCallback() {
            @Override
            public void onSuccess(String documentId) {
                successId.set(documentId);
            }

            @Override
            public void onFailure(String message) {
                failureMessage.set(message);
            }
        });

        assertEquals(eventId, successId.get());
        assertNull(failureMessage.get());
        verify(documentReference).update(updates);
    }

    @Test
    public void updateEvent_onFailure_forwardsErrorMessage() {
        String eventId = "event-456";
        Map<String, Object> updates = new HashMap<>();
        updates.put("status", "APPROVED");

        DocumentReference documentReference = mock(DocumentReference.class);
        @SuppressWarnings("unchecked")
        Task<Void> updateTask = mock(Task.class);

        when(mockEventsCollection.document(eventId)).thenReturn(documentReference);
        when(documentReference.update(updates)).thenReturn(updateTask);
        when(updateTask.addOnSuccessListener(any())).thenReturn(updateTask);
        when(updateTask.addOnFailureListener(any())).thenAnswer(invocation -> {
            OnFailureListener listener = invocation.getArgument(0);
            listener.onFailure(new RuntimeException("update failed"));
            return updateTask;
        });

        AtomicReference<String> successId = new AtomicReference<>();
        AtomicReference<String> failureMessage = new AtomicReference<>();

        repository.updateEvent(eventId, updates, new FirestoreEventRepository.OnWriteCallback() {
            @Override
            public void onSuccess(String documentId) {
                successId.set(documentId);
            }

            @Override
            public void onFailure(String message) {
                failureMessage.set(message);
            }
        });

        assertNull(successId.get());
        assertEquals("update failed", failureMessage.get());
        verify(documentReference).update(updates);
    }
}
