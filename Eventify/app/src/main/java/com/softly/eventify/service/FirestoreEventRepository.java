package com.softly.eventify.service;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.WriteBatch;
import com.softly.eventify.model.FirestoreEvent;
import com.softly.eventify.organiser.OrganiserSession;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Repository for Firestore event and organiser-profile operations.
 *
 * Collections:
 *   events/       — event documents (keyed by auto-generated Firestore ID)
 *   organisers/   — organiser profile documents (keyed by Firebase Auth UID)
 */
public class FirestoreEventRepository {

    private static final String COL_EVENTS     = "events";
    private static final String COL_ORGANISERS = "organisers";

    // ── Callback interfaces ───────────────────────────────────────────────────

    public interface OnEventsLoadedCallback {
        void onSuccess(List<FirestoreEvent> events);
        void onFailure(String message);
    }

    public interface OnEventLoadedCallback {
        void onSuccess(FirestoreEvent event);
        void onFailure(String message);
    }

    public interface OnWriteCallback {
        void onSuccess(String documentId);
        void onFailure(String message);
    }

    public interface OnOperationCallback {
        void onSuccess();
        void onFailure(String message);
    }

    public interface OnProfileLoadedCallback {
        void onSuccess(String username, String department);
        void onFailure(String message);
    }

    // ── Singleton ─────────────────────────────────────────────────────────────

    private static FirestoreEventRepository instance;
    private final FirebaseFirestore db;

    private FirestoreEventRepository() {
        db = FirebaseFirestore.getInstance();
    }

    public static FirestoreEventRepository getInstance() {
        if (instance == null) {
            instance = new FirestoreEventRepository();
        }
        return instance;
    }

    // ── Organiser profile ─────────────────────────────────────────────────────

    /**
     * Fetches or bootstraps the organiser profile document for the given UID.
     * If no document exists, creates one with the email as the username.
     */
    public void fetchOrCreateOrganiserProfile(String uid, String email, OnProfileLoadedCallback callback) {
        db.collection(COL_ORGANISERS).document(uid)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot.exists()) {
                        String username   = snapshot.getString("username");
                        String department = snapshot.getString("department");
                        callback.onSuccess(
                                username   != null ? username   : email,
                                department != null ? department : "CCA"
                        );
                    } else {
                        // First login — bootstrap the profile
                        Map<String, Object> profile = new HashMap<>();
                        profile.put("uid",        uid);
                        profile.put("email",      email);
                        profile.put("username",   email.split("@")[0]);
                        profile.put("department", "CCA");
                        db.collection(COL_ORGANISERS).document(uid).set(profile)
                                .addOnSuccessListener(v ->
                                        callback.onSuccess((String) profile.get("username"), "CCA"))
                                .addOnFailureListener(e ->
                                        callback.onFailure(e.getMessage()));
                    }
                })
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    /** Fetches the profileImageUrl field for an organiser, or null if not set. */
    public void getOrganiserProfileImageUrl(String uid, OnProfileImageUrlCallback callback) {
        db.collection(COL_ORGANISERS).document(uid)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot.exists()) {
                        callback.onResult(snapshot.getString("profileImageUrl"));
                    } else {
                        callback.onResult(null);
                    }
                })
                .addOnFailureListener(e -> callback.onResult(null));
    }

    /** Persists a new profile image URL for the given organiser (fire-and-forget). */
    public void updateOrganiserProfileImageUrl(String uid, String url) {
        Map<String, Object> update = new HashMap<>();
        update.put("profileImageUrl", url);
        db.collection(COL_ORGANISERS).document(uid).update(update);
    }

    public interface OnProfileImageUrlCallback {
        void onResult(String url);
    }

    // ── Event reads ───────────────────────────────────────────────────────────

    /**
     * Attaches a real-time listener for all events in the system.
     * Returns a {@link ListenerRegistration} that the caller must remove.
     */
    public ListenerRegistration listenToAllEvents(OnEventsLoadedCallback callback) {
        return db.collection(COL_EVENTS)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) {
                        callback.onFailure(error.getMessage());
                        return;
                    }
                    if (snapshots == null) {
                        callback.onSuccess(new ArrayList<>());
                        return;
                    }
                    List<FirestoreEvent> events = new ArrayList<>();
                    for (com.google.firebase.firestore.DocumentSnapshot doc : snapshots.getDocuments()) {
                        FirestoreEvent event = doc.toObject(FirestoreEvent.class);
                        if (event != null) {
                            event.setId(doc.getId());
                            events.add(event);
                        }
                    }
                    callback.onSuccess(events);
                });
    }

    /** One-shot fetch of all events in the system. */
    public void getAllEvents(OnEventsLoadedCallback callback) {
        db.collection(COL_EVENTS)
                .get()
                .addOnSuccessListener(snapshots -> {
                    List<FirestoreEvent> events = new ArrayList<>();
                    for (com.google.firebase.firestore.DocumentSnapshot doc : snapshots.getDocuments()) {
                        FirestoreEvent event = doc.toObject(FirestoreEvent.class);
                        if (event != null) {
                            event.setId(doc.getId());
                            events.add(event);
                        }
                    }
                    callback.onSuccess(events);
                })
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    /**
     * Attaches a real-time listener for all events belonging to the given organiser.
     * Returns a {@link ListenerRegistration} that the caller must remove (e.g. in onDestroyView).
     */
    public ListenerRegistration listenToOrganiserEvents(String organiserUid, OnEventsLoadedCallback callback) {
        return db.collection(COL_EVENTS)
                .whereEqualTo("organiserUid", organiserUid)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) {
                        callback.onFailure(error.getMessage());
                        return;
                    }
                    if (snapshots == null) {
                        callback.onSuccess(new ArrayList<>());
                        return;
                    }
                    List<FirestoreEvent> events = new ArrayList<>();
                    for (com.google.firebase.firestore.DocumentSnapshot doc : snapshots.getDocuments()) {
                        FirestoreEvent event = doc.toObject(FirestoreEvent.class);
                        if (event != null) {
                            event.setId(doc.getId());
                            events.add(event);
                        }
                    }
                    callback.onSuccess(events);
                });
    }

    /** One-shot fetch of all events for a given organiser. */
    public void getOrganiserEvents(String organiserUid, OnEventsLoadedCallback callback) {
        db.collection(COL_EVENTS)
                .whereEqualTo("organiserUid", organiserUid)
                .get()
                .addOnSuccessListener(snapshots -> {
                    List<FirestoreEvent> events = new ArrayList<>();
                    for (com.google.firebase.firestore.DocumentSnapshot doc : snapshots.getDocuments()) {
                        FirestoreEvent event = doc.toObject(FirestoreEvent.class);
                        if (event != null) {
                            event.setId(doc.getId());
                            events.add(event);
                        }
                    }
                    callback.onSuccess(events);
                })
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    /** Fetches a single event by its Firestore document ID. */
    public void getEventById(String eventId, OnEventLoadedCallback callback) {
        db.collection(COL_EVENTS).document(eventId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.exists()) {
                        callback.onFailure("Event not found.");
                        return;
                    }
                    FirestoreEvent event = snapshot.toObject(FirestoreEvent.class);
                    if (event != null) event.setId(snapshot.getId());
                    callback.onSuccess(event);
                })
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    // ── Event writes ──────────────────────────────────────────────────────────

    /** Creates a new event document. The Firestore auto-generated ID is returned in the callback. */
    public void createEvent(Map<String, Object> data, OnWriteCallback callback) {
        db.collection(COL_EVENTS)
                .add(data)
                .addOnSuccessListener(ref -> callback.onSuccess(ref.getId()))
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    /** Updates specific fields of an existing event document. */
    public void updateEvent(String eventId, Map<String, Object> updates, OnWriteCallback callback) {
        db.collection(COL_EVENTS).document(eventId)
                .update(updates)
                .addOnSuccessListener(v -> callback.onSuccess(eventId))
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    /** Convenience: update only the status field of an event. */
    public void updateEventStatus(String eventId, String newStatus, OnOperationCallback callback) {
        Map<String, Object> update = new HashMap<>();
        update.put("status", newStatus);
        db.collection(COL_EVENTS).document(eventId)
                .update(update)
                .addOnSuccessListener(v -> { if (callback != null) callback.onSuccess(); })
                .addOnFailureListener(e -> { if (callback != null) callback.onFailure(e.getMessage()); });
    }

    /**
     * Checks all events in the provided list and auto-completes any whose date has passed
     * and whose status is not already terminal (COMPLETED / REJECTED / CANCELLED).
     * Writes are fire-and-forget (no callback needed for the caller).
     */
    public void autoCompleteExpiredEvents(List<FirestoreEvent> events) {
        long now = System.currentTimeMillis();
        WriteBatch batch = db.batch();
        boolean hasBatchWork = false;

        for (FirestoreEvent event : events) {
            if (event.getDateEpoch() > 0
                    && event.getDateEpoch() < now
                    && !"COMPLETED".equals(event.getStatus())
                    && !"REJECTED".equals(event.getStatus())
                    && !"CANCELLED".equals(event.getStatus())) {

                DocumentReference ref = db.collection(COL_EVENTS).document(event.getId());
                batch.update(ref, "status", "COMPLETED");
                hasBatchWork = true;
            }
        }

        if (hasBatchWork) {
            batch.commit(); // fire-and-forget; UI listener will pick up the changes
        }
    }
}
