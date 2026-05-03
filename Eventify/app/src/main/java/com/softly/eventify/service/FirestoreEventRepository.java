package com.softly.eventify.service;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldPath;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.WriteBatch;
import com.softly.eventify.model.FirestoreEvent;
import com.softly.eventify.model.FirestoreNotification;
import com.softly.eventify.model.FirestorePRRequest;
import com.softly.eventify.model.FirestoreReview;
import com.softly.eventify.organiser.OrganiserSession;

import java.util.ArrayList;
import java.util.Arrays;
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

    private static final String COL_EVENTS                   = "events";
    private static final String COL_ORGANISERS               = "organisers";
    private static final String COL_NOTIFICATIONS            = "notifications";
    private static final String COL_PR_REQUESTS              = "pr_requests";
    private static final String COL_VENUE_BOOKINGS           = "venue_bookings";
    private static final String COL_ORGANISER_NOTIFICATIONS  = "organiser_notifications";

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

    public interface OnNotificationsLoadedCallback {
        void onSuccess(List<FirestoreNotification> notifications);
        void onFailure(String message);
    }

    public interface OnStudentProfileLoadedCallback {
        void onSuccess(String name, String email,
                       List<String> interestNames, List<String> rsvpedEventIds,
                       List<String> likedEventIds, List<String> attendedEventIds,
                       List<String> reviewedEventIds);
        void onFailure(String message);
    }

    public interface OnReviewsLoadedCallback {
        void onSuccess(List<FirestoreReview> reviews);
        void onFailure(String message);
    }

    public interface OnAttendeesLoadedCallback {
        void onSuccess(List<AttendeeInfo> attendees);
        void onFailure(String message);
    }

    public interface OnPRRequestsLoadedCallback {
        void onSuccess(List<FirestorePRRequest> requests);
        void onFailure(String message);
    }

    public interface OnPRRequestLoadedCallback {
        void onSuccess(FirestorePRRequest request);
        void onFailure(String message);
    }

    public interface OnDelegateStudentsCallback {
        void onSuccess(List<Map<String, Object>> delegates);
        void onFailure(String message);
    }

    public interface OnDelegateOrganisersCallback {
        void onSuccess(List<Map<String, Object>> organisers);
        void onFailure(String message);
    }

    public static class AttendeeInfo {
        public final String uid;
        public final String name;
        public final String email;
        public final boolean attended;

        public AttendeeInfo(String uid, String name, String email, boolean attended) {
            this.uid = uid;
            this.name  = name;
            this.email = email;
            this.attended = attended;
        }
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

    private static final String COL_ADMINS = "admins";

    // ── Admin profile ─────────────────────────────────────────────────────────

    /** Fetches or bootstraps the admin profile document for the given UID. */
    public void fetchOrCreateAdminProfile(String uid, String email, OnProfileLoadedCallback callback) {
        db.collection(COL_ADMINS).document(uid)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot.exists()) {
                        String name       = snapshot.getString("name");
                        String department = snapshot.getString("department");
                        callback.onSuccess(
                                name       != null ? name       : email,
                                department != null ? department : "CCA"
                        );
                    } else {
                        Map<String, Object> profile = new HashMap<>();
                        profile.put("uid",        uid);
                        profile.put("email",      email);
                        profile.put("name",       email.split("@")[0]);
                        profile.put("department", "CCA");
                        db.collection(COL_ADMINS).document(uid).set(profile)
                                .addOnSuccessListener(v ->
                                        callback.onSuccess((String) profile.get("name"), "CCA"))
                                .addOnFailureListener(e ->
                                        callback.onFailure(e.getMessage()));
                    }
                })
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    // ── Student profile image ─────────────────────────────────────────────────

    /** Fetches the profileImageUrl for a student, or null if not set. */
    public void getStudentProfileImageUrl(String uid, OnProfileImageUrlCallback callback) {
        db.collection("users").document(uid)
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

    /** Persists a new profile image URL for the given student (fire-and-forget). */
    public void updateStudentProfileImageUrl(String uid, String url) {
        Map<String, Object> update = new HashMap<>();
        update.put("profileImageUrl", url);
        db.collection("users").document(uid).update(update);
    }

    // ── Organiser profile ─────────────────────────────────────────────────────

    /**
     * Fetches or bootstraps the organiser profile document for the given UID.
     * If no document exists, creates one with the email as the username.
     */
    /** Creates a new organiser profile document in Firestore. Called by the admin when provisioning accounts. */
    public void createOrganiserProfile(String uid, String email, String username,
                                       String department, OnOperationCallback callback) {
        Map<String, Object> profile = new HashMap<>();
        profile.put("uid",        uid);
        profile.put("email",      email);
        profile.put("username",   username);
        profile.put("department", department);
        db.collection(COL_ORGANISERS).document(uid)
                .set(profile)
                .addOnSuccessListener(v -> { if (callback != null) callback.onSuccess(); })
                .addOnFailureListener(e -> { if (callback != null) callback.onFailure(e.getMessage()); });
    }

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

    /** Fetches the profileImageUrl field for an admin, or null if not set. */
    public void getAdminProfileImageUrl(String uid, OnProfileImageUrlCallback callback) {
        db.collection(COL_ADMINS).document(uid)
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

    /** Persists a new profile image URL for the given admin (fire-and-forget). */
    public void updateAdminProfileImageUrl(String uid, String url) {
        Map<String, Object> update = new HashMap<>();
        update.put("profileImageUrl", url);
        db.collection(COL_ADMINS).document(uid).update(update);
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

    /** Real-time listener for events in a specific department — admin portal. */
    public ListenerRegistration listenToAllEventsByDepartment(String department, OnEventsLoadedCallback callback) {
        return db.collection(COL_EVENTS)
                .whereEqualTo("department", department)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) { callback.onFailure(error.getMessage()); return; }
                    if (snapshots == null) { callback.onSuccess(new ArrayList<>()); return; }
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
                .addOnSuccessListener(ref -> {
                    // Send admin notification
                    String dept = (String) data.get("department");
                    if (dept != null) {
                        Map<String, Object> notif = new HashMap<>();
                        notif.put("type", "NEW_EVENT");
                        notif.put("title", data.get("title"));
                        notif.put("organiserName", data.get("organiserName"));
                        notif.put("message", "New event request submitted by " + data.get("organiserName") + ".");
                        notif.put("requestId", ref.getId());
                        notif.put("sentAt", System.currentTimeMillis());
                        sendAdminNotification(dept, notif, null);
                    }
                    callback.onSuccess(ref.getId());
                })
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

    // ── Student-facing event reads ────────────────────────────────────────────

    /**
     * Real-time listener for all APPROVED events — used by the student explore feed.
     * Results are ordered newest-first by createdAt.
     */
    public ListenerRegistration listenToApprovedEvents(OnEventsLoadedCallback callback) {
        // NOTE: No orderBy here — that would require a composite Firestore index.
        // Sorting is done client-side in ExploreFragment.toCardItems().
        return db.collection(COL_EVENTS)
                .whereEqualTo("status", "APPROVED")
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) { callback.onFailure(error.getMessage()); return; }
                    if (snapshots == null) { callback.onSuccess(new ArrayList<>()); return; }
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

    /**
     * Real-time listener for APPROVED and COMPLETED events — used by the student explore feed
     * so that past events (status=COMPLETED) are also visible in the Past Events tab.
     */
    public ListenerRegistration listenToStudentEvents(OnEventsLoadedCallback callback) {
        return db.collection(COL_EVENTS)
                .whereIn("status", Arrays.asList("APPROVED", "COMPLETED"))
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) { callback.onFailure(error.getMessage()); return; }
                    if (snapshots == null) { callback.onSuccess(new ArrayList<>()); return; }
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

    // ── Notifications ─────────────────────────────────────────────────────────

    /**
     * Real-time listener for all notifications, ordered most-recent first.
     * Used by the student notification screen.
     */
    public ListenerRegistration listenToNotifications(OnNotificationsLoadedCallback callback) {
        return db.collection(COL_NOTIFICATIONS)
                .orderBy("sentAt", Query.Direction.DESCENDING)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) { callback.onFailure(error.getMessage()); return; }
                    if (snapshots == null) { callback.onSuccess(new ArrayList<>()); return; }
                    List<FirestoreNotification> list = new ArrayList<>();
                    for (com.google.firebase.firestore.DocumentSnapshot doc : snapshots.getDocuments()) {
                        FirestoreNotification n = doc.toObject(FirestoreNotification.class);
                        if (n != null) {
                            n.setId(doc.getId());
                            list.add(n);
                        }
                    }
                    callback.onSuccess(list);
                });
    }

    /**
     * Writes a notification document to Firestore.
     * Called by the organiser portal when sending a notification to all students.
     */
    public void sendNotification(Map<String, Object> data, OnWriteCallback callback) {
        db.collection(COL_NOTIFICATIONS)
                .add(data)
                .addOnSuccessListener(ref -> callback.onSuccess(ref.getId()))
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    /**
     * Writes a reminder notification to Firestore and increments the event's remindersSent counter.
     * The counter advances 0 → 1 → 2; at 2 no more reminders can be sent.
     */
    public void sendReminderNotification(String eventId, Map<String, Object> notificationData,
                                         OnOperationCallback callback) {
        db.collection(COL_NOTIFICATIONS)
                .add(notificationData)
                .addOnSuccessListener(ref ->
                    db.collection(COL_EVENTS).document(eventId)
                            .update("remindersSent", com.google.firebase.firestore.FieldValue.increment(1))
                            .addOnSuccessListener(v -> { if (callback != null) callback.onSuccess(); })
                            .addOnFailureListener(e -> { if (callback != null) callback.onFailure(e.getMessage()); })
                )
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

    // ── Student profile ───────────────────────────────────────────────────────

    /**
     * Fetches the student profile document from users/{uid}.
     * If no document exists, returns safe defaults.
     */
    @SuppressWarnings("unchecked")
    public void fetchStudentProfile(String uid, String fallbackEmail,
                                    OnStudentProfileLoadedCallback callback) {
        db.collection("users").document(uid)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (snapshot.exists()) {
                        // Support both "name" (lowercase) and "Name" (legacy capitalised)
                        String name  = snapshot.getString("name");
                        if (name  == null) name  = snapshot.getString("Name");

                        String email = snapshot.getString("email");
                        if (email == null) email = snapshot.getString("Email");

                        List<String> interests = (List<String>) snapshot.get("interests");
                        if (interests == null) interests = (List<String>) snapshot.get("Interests");

                        List<String> rsvpIds     = (List<String>) snapshot.get("rsvpedEventIds");
                        List<String> likedIds    = (List<String>) snapshot.get("likedEventIds");
                        List<String> attendedIds = (List<String>) snapshot.get("attendedEventIds");
                        List<String> reviewedIds = (List<String>) snapshot.get("reviewedEventIds");

                        callback.onSuccess(
                                name  != null ? name  : fallbackEmail,
                                email != null ? email : fallbackEmail,
                                interests    != null ? interests    : new ArrayList<>(),
                                rsvpIds      != null ? rsvpIds      : new ArrayList<>(),
                                likedIds     != null ? likedIds     : new ArrayList<>(),
                                attendedIds  != null ? attendedIds  : new ArrayList<>(),
                                reviewedIds  != null ? reviewedIds  : new ArrayList<>()
                        );
                    } else {
                        callback.onSuccess(fallbackEmail, fallbackEmail,
                                new ArrayList<>(), new ArrayList<>(), new ArrayList<>(),
                                new ArrayList<>(), new ArrayList<>());
                    }
                })
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    /**
     * Updates the student's display name in Firestore.
     * Writes to both "name" and "Name" keys so the document stays consistent
     * regardless of which key was originally written.
     */
    public void updateStudentName(String uid, String newName, OnOperationCallback callback) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("name", newName);
        updates.put("Name", newName);   // keep legacy key in sync
        db.collection("users").document(uid)
                .update(updates)
                .addOnSuccessListener(v -> { if (callback != null) callback.onSuccess(); })
                .addOnFailureListener(e -> { if (callback != null) callback.onFailure(e.getMessage()); });
    }

    /** Saves the student's interest list to users/{uid}.interests (and legacy "Interests" key). */
    public void updateStudentInterests(String uid, List<String> interestNames,
                                       OnOperationCallback callback) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("interests", interestNames);
        updates.put("Interests", interestNames);  // keep legacy key in sync
        db.collection("users").document(uid)
                .update(updates)
                .addOnSuccessListener(v -> { if (callback != null) callback.onSuccess(); })
                .addOnFailureListener(e -> { if (callback != null) callback.onFailure(e.getMessage()); });
    }

    /**
     * Atomically RSVPs a student to an event:
     * adds eventId to users/{uid}.rsvpedEventIds and increments events/{eventId}.signupsCount.
     */
    public void rsvpToEvent(String uid, String eventId, OnOperationCallback callback) {
        WriteBatch batch = db.batch();
        batch.update(db.collection("users").document(uid),
                "rsvpedEventIds", FieldValue.arrayUnion(eventId));
        batch.update(db.collection(COL_EVENTS).document(eventId),
                "signupsCount", FieldValue.increment(1));
        batch.commit()
                .addOnSuccessListener(v -> { if (callback != null) callback.onSuccess(); })
                .addOnFailureListener(e -> { if (callback != null) callback.onFailure(e.getMessage()); });
    }

    /**
     * Atomically cancels a student's RSVP:
     * removes eventId from users/{uid}.rsvpedEventIds and decrements events/{eventId}.signupsCount.
     */
    public void cancelRsvp(String uid, String eventId, OnOperationCallback callback) {
        WriteBatch batch = db.batch();
        batch.update(db.collection("users").document(uid),
                "rsvpedEventIds", FieldValue.arrayRemove(eventId));
        batch.update(db.collection(COL_EVENTS).document(eventId),
                "signupsCount", FieldValue.increment(-1));
        batch.commit()
                .addOnSuccessListener(v -> { if (callback != null) callback.onSuccess(); })
                .addOnFailureListener(e -> { if (callback != null) callback.onFailure(e.getMessage()); });
    }

    // ── Likes ─────────────────────────────────────────────────────────────────

    /** Adds eventId to users/{uid}.likedEventIds. */
    public void likeEvent(String uid, String eventId, OnOperationCallback callback) {
        db.collection("users").document(uid)
                .update("likedEventIds", FieldValue.arrayUnion(eventId))
                .addOnSuccessListener(v -> { if (callback != null) callback.onSuccess(); })
                .addOnFailureListener(e -> { if (callback != null) callback.onFailure(e.getMessage()); });
    }

    /** Removes eventId from users/{uid}.likedEventIds. */
    public void unlikeEvent(String uid, String eventId, OnOperationCallback callback) {
        db.collection("users").document(uid)
                .update("likedEventIds", FieldValue.arrayRemove(eventId))
                .addOnSuccessListener(v -> { if (callback != null) callback.onSuccess(); })
                .addOnFailureListener(e -> { if (callback != null) callback.onFailure(e.getMessage()); });
    }

    /**
     * Fetches event documents for a given list of Firestore document IDs.
     * Uses whereIn on FieldPath.documentId() — Firestore limits this to 30 IDs at a time.
     */
    public void getEventsByIds(List<String> ids, OnEventsLoadedCallback callback) {
        if (ids == null || ids.isEmpty()) {
            callback.onSuccess(new ArrayList<>());
            return;
        }
        // Firestore whereIn limit is 30; chunk if needed
        List<String> chunk = ids.size() > 30 ? ids.subList(0, 30) : ids;
        db.collection(COL_EVENTS)
                .whereIn(FieldPath.documentId(), chunk)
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

    // ── PR Requests ───────────────────────────────────────────────────────────

    /** Creates a new PR request document; returns the auto-generated document ID. */
    public void createPRRequest(Map<String, Object> data, OnWriteCallback callback) {
        db.collection(COL_PR_REQUESTS)
                .add(data)
                .addOnSuccessListener(ref -> {
                    // Send admin notification
                    String dept = (String) data.get("department");
                    if (dept != null) {
                        Map<String, Object> notif = new HashMap<>();
                        notif.put("type", "NEW_PR_REQUEST");
                        notif.put("title", data.get("purpose"));
                        notif.put("organiserName", data.get("organiserName"));
                        notif.put("message", "New PR request submitted by " + data.get("organiserName") + ".");
                        notif.put("requestId", ref.getId());
                        notif.put("sentAt", System.currentTimeMillis());
                        sendAdminNotification(dept, notif, null);
                    }
                    callback.onSuccess(ref.getId());
                })
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    /** Updates specific fields of an existing PR request document. */
    public void updatePRRequest(String id, Map<String, Object> updates, OnWriteCallback callback) {
        db.collection(COL_PR_REQUESTS).document(id)
                .update(updates)
                .addOnSuccessListener(v -> callback.onSuccess(id))
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    /** Convenience: update only the status field of a PR request. */
    public void updatePRRequestStatus(String id, String newStatus, OnOperationCallback callback) {
        Map<String, Object> update = new HashMap<>();
        update.put("status", newStatus);
        db.collection(COL_PR_REQUESTS).document(id)
                .update(update)
                .addOnSuccessListener(v -> { if (callback != null) callback.onSuccess(); })
                .addOnFailureListener(e -> { if (callback != null) callback.onFailure(e.getMessage()); });
    }

    /** Fetches a single PR request by its Firestore document ID. */
    public void getPRRequestById(String id, OnPRRequestLoadedCallback callback) {
        db.collection(COL_PR_REQUESTS).document(id)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.exists()) {
                        callback.onFailure("PR request not found.");
                        return;
                    }
                    FirestorePRRequest req = snapshot.toObject(FirestorePRRequest.class);
                    if (req != null) req.setId(snapshot.getId());
                    callback.onSuccess(req);
                })
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    /**
     * Real-time listener for ALL PR requests — used by the admin portal.
     * Ordered newest-first by createdAt.
     */
    public ListenerRegistration listenToAllPRRequests(OnPRRequestsLoadedCallback callback) {
        return db.collection(COL_PR_REQUESTS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) { callback.onFailure(error.getMessage()); return; }
                    if (snapshots == null) { callback.onSuccess(new ArrayList<>()); return; }
                    List<FirestorePRRequest> list = new ArrayList<>();
                    for (com.google.firebase.firestore.DocumentSnapshot doc : snapshots.getDocuments()) {
                        FirestorePRRequest req = doc.toObject(FirestorePRRequest.class);
                        if (req != null) {
                            req.setId(doc.getId());
                            list.add(req);
                        }
                    }
                    callback.onSuccess(list);
                });
    }

    /** Real-time listener for PR requests in a specific department — admin portal. */
    public ListenerRegistration listenToAllPRRequestsByDepartment(String department,
                                                                   OnPRRequestsLoadedCallback callback) {
        return db.collection(COL_PR_REQUESTS)
                .whereEqualTo("department", department)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) { callback.onFailure(error.getMessage()); return; }
                    if (snapshots == null) { callback.onSuccess(new ArrayList<>()); return; }
                    List<FirestorePRRequest> list = new ArrayList<>();
                    for (com.google.firebase.firestore.DocumentSnapshot doc : snapshots.getDocuments()) {
                        FirestorePRRequest req = doc.toObject(FirestorePRRequest.class);
                        if (req != null) {
                            req.setId(doc.getId());
                            list.add(req);
                        }
                    }
                    callback.onSuccess(list);
                });
    }

    /**
     * Real-time listener for a specific organiser's PR requests.
     * Used by the organiser's "My PR Requests" view.
     */
    public ListenerRegistration listenToOrganiserPRRequests(String organiserUid,
                                                             OnPRRequestsLoadedCallback callback) {
        return db.collection(COL_PR_REQUESTS)
                .whereEqualTo("organiserUid", organiserUid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) { callback.onFailure(error.getMessage()); return; }
                    if (snapshots == null) { callback.onSuccess(new ArrayList<>()); return; }
                    List<FirestorePRRequest> list = new ArrayList<>();
                    for (com.google.firebase.firestore.DocumentSnapshot doc : snapshots.getDocuments()) {
                        FirestorePRRequest req = doc.toObject(FirestorePRRequest.class);
                        if (req != null) {
                            req.setId(doc.getId());
                            list.add(req);
                        }
                    }
                    callback.onSuccess(list);
                });
    }

    // ── Venue Bookings ────────────────────────────────────────────────────────

    public interface OnVenueBookingsLoadedCallback {
        void onSuccess(List<com.softly.eventify.model.FirestoreVenueBooking> bookings);
        void onFailure(String message);
    }

    public interface OnVenueBookingLoadedCallback {
        void onSuccess(com.softly.eventify.model.FirestoreVenueBooking booking);
        void onFailure(String message);
    }

    public void createVenueBooking(Map<String, Object> data, OnWriteCallback callback) {
        db.collection(COL_VENUE_BOOKINGS)
                .add(data)
                .addOnSuccessListener(ref -> {
                    // Send admin notification
                    String dept = (String) data.get("department");
                    if (dept != null) {
                        Map<String, Object> notif = new HashMap<>();
                        notif.put("type", "NEW_VENUE_BOOKING");
                        notif.put("title", data.get("title"));
                        notif.put("organiserName", data.get("organiserName"));
                        notif.put("message", "New venue booking request submitted by " + data.get("organiserName") + ".");
                        notif.put("requestId", ref.getId());
                        notif.put("sentAt", System.currentTimeMillis());
                        sendAdminNotification(dept, notif, null);
                    }
                    callback.onSuccess(ref.getId());
                })
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    public void updateVenueBooking(String id, Map<String, Object> updates, OnWriteCallback callback) {
        db.collection(COL_VENUE_BOOKINGS).document(id)
                .update(updates)
                .addOnSuccessListener(v -> callback.onSuccess(id))
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    public void getVenueBookingById(String id, OnVenueBookingLoadedCallback callback) {
        db.collection(COL_VENUE_BOOKINGS).document(id)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.exists()) { callback.onFailure("Not found."); return; }
                    com.softly.eventify.model.FirestoreVenueBooking b =
                            snapshot.toObject(com.softly.eventify.model.FirestoreVenueBooking.class);
                    if (b != null) b.setId(snapshot.getId());
                    callback.onSuccess(b);
                })
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    /** Real-time listener for ALL venue bookings — admin portal, newest first. */
    public ListenerRegistration listenToAllVenueBookings(OnVenueBookingsLoadedCallback callback) {
        return db.collection(COL_VENUE_BOOKINGS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) { callback.onFailure(error.getMessage()); return; }
                    if (snapshots == null) { callback.onSuccess(new ArrayList<>()); return; }
                    List<com.softly.eventify.model.FirestoreVenueBooking> list = new ArrayList<>();
                    for (com.google.firebase.firestore.DocumentSnapshot doc : snapshots.getDocuments()) {
                        com.softly.eventify.model.FirestoreVenueBooking b =
                                doc.toObject(com.softly.eventify.model.FirestoreVenueBooking.class);
                        if (b != null) { b.setId(doc.getId()); list.add(b); }
                    }
                    callback.onSuccess(list);
                });
    }

    /** Real-time listener for venue bookings in a specific department — admin portal. */
    public ListenerRegistration listenToAllVenueBookingsByDepartment(String department,
                                                                      OnVenueBookingsLoadedCallback callback) {
        return db.collection(COL_VENUE_BOOKINGS)
                .whereEqualTo("department", department)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) { callback.onFailure(error.getMessage()); return; }
                    if (snapshots == null) { callback.onSuccess(new ArrayList<>()); return; }
                    List<com.softly.eventify.model.FirestoreVenueBooking> list = new ArrayList<>();
                    for (com.google.firebase.firestore.DocumentSnapshot doc : snapshots.getDocuments()) {
                        com.softly.eventify.model.FirestoreVenueBooking b =
                                doc.toObject(com.softly.eventify.model.FirestoreVenueBooking.class);
                        if (b != null) { b.setId(doc.getId()); list.add(b); }
                    }
                    list.sort((b1, b2) -> Long.compare(b2.getCreatedAt(), b1.getCreatedAt()));
                    callback.onSuccess(list);
                });
    }

    /** Real-time listener for a specific organiser's venue bookings, newest first. */
    public ListenerRegistration listenToOrganiserVenueBookings(String organiserUid,
                                                                OnVenueBookingsLoadedCallback callback) {
        return db.collection(COL_VENUE_BOOKINGS)
                .whereEqualTo("organiserUid", organiserUid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) { callback.onFailure(error.getMessage()); return; }
                    if (snapshots == null) { callback.onSuccess(new ArrayList<>()); return; }
                    List<com.softly.eventify.model.FirestoreVenueBooking> list = new ArrayList<>();
                    for (com.google.firebase.firestore.DocumentSnapshot doc : snapshots.getDocuments()) {
                        com.softly.eventify.model.FirestoreVenueBooking b =
                                doc.toObject(com.softly.eventify.model.FirestoreVenueBooking.class);
                        if (b != null) { b.setId(doc.getId()); list.add(b); }
                    }
                    callback.onSuccess(list);
                });
    }

    // ── Organiser Notifications ───────────────────────────────────────────────

    /**
     * Writes an organiser notification to organiser_notifications/{organiserUid}/items.
     * Called by the admin portal when approving or rejecting a PR request.
     */
    public void sendOrganiserNotification(String organiserUid, Map<String, Object> data,
                                          OnWriteCallback callback) {
        db.collection(COL_ORGANISER_NOTIFICATIONS)
                .document(organiserUid)
                .collection("items")
                .add(data)
                .addOnSuccessListener(ref -> callback.onSuccess(ref.getId()))
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    /**
     * Real-time listener for organiser notifications (newest first).
     * Used by OrganiserNotificationsActivity.
     */
    public ListenerRegistration listenToOrganiserNotifications(String organiserUid,
                                                                OnOrganiserNotificationsCallback callback) {
        return db.collection(COL_ORGANISER_NOTIFICATIONS)
                .document(organiserUid)
                .collection("items")
                .orderBy("sentAt", Query.Direction.DESCENDING)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) { callback.onFailure(error.getMessage()); return; }
                    if (snapshots == null) { callback.onSuccess(new ArrayList<>()); return; }
                    List<Map<String, Object>> list = new ArrayList<>();
                    for (com.google.firebase.firestore.DocumentSnapshot doc : snapshots.getDocuments()) {
                        Map<String, Object> item = doc.getData();
                        if (item != null) {
                            item.put("id", doc.getId());
                            list.add(item);
                        }
                    }
                    callback.onSuccess(list);
                });
    }

    public interface OnOrganiserNotificationsCallback {
        void onSuccess(List<Map<String, Object>> notifications);
        void onFailure(String message);
    }

    /**
     * Atomically marks a student as having attended an event:
     * adds eventId to users/{uid}.attendedEventIds and increments events/{eventId}.attendeeCount.
     */
    public void markAttendance(String eventId, String studentId, OnOperationCallback callback) {
        WriteBatch batch = db.batch();
        batch.update(db.collection("users").document(studentId),
                "attendedEventIds", FieldValue.arrayUnion(eventId));
        batch.update(db.collection(COL_EVENTS).document(eventId),
                "attendeeCount", FieldValue.increment(1));
        batch.commit()
                .addOnSuccessListener(v -> { if (callback != null) callback.onSuccess(); })
                .addOnFailureListener(e -> { if (callback != null) callback.onFailure(e.getMessage()); });
    }

    /**
     * Reverses a manual attendance mark:
     * removes eventId from users/{uid}.attendedEventIds and decrements events/{eventId}.attendeeCount.
     */
    public void unmarkAttendance(String eventId, String studentId, OnOperationCallback callback) {
        WriteBatch batch = db.batch();
        batch.update(db.collection("users").document(studentId),
                "attendedEventIds", FieldValue.arrayRemove(eventId));
        batch.update(db.collection(COL_EVENTS).document(eventId),
                "attendeeCount", FieldValue.increment(-1));
        batch.commit()
                .addOnSuccessListener(v -> { if (callback != null) callback.onSuccess(); })
                .addOnFailureListener(e -> { if (callback != null) callback.onFailure(e.getMessage()); });
    }

    // ── Reviews ───────────────────────────────────────────────────────────────

    /**
     * Submits a student review for a completed event.
     * Writes to events/{eventId}/reviews, records the eventId in the user's reviewedEventIds,
     * and recalculates the event's average rating.
     */
    public void submitReview(String eventId, String studentId, String studentName,
                             String studentEmail, int rating, String comment,
                             OnOperationCallback callback) {
        Map<String, Object> reviewData = new HashMap<>();
        reviewData.put("studentId",    studentId);
        reviewData.put("studentName",  studentName);
        reviewData.put("studentEmail", studentEmail != null ? studentEmail : "");
        reviewData.put("rating",       rating);
        reviewData.put("comment",      comment != null ? comment : "");
        reviewData.put("timestamp",    System.currentTimeMillis());

        db.collection(COL_EVENTS).document(eventId)
                .collection("reviews")
                .add(reviewData)
                .addOnSuccessListener(ref ->
                        db.collection("users").document(studentId)
                                .update("reviewedEventIds", FieldValue.arrayUnion(eventId))
                                .addOnSuccessListener(v -> recalculateEventRating(eventId, callback))
                                .addOnFailureListener(e -> {
                                    if (callback != null) callback.onFailure(e.getMessage());
                                })
                )
                .addOnFailureListener(e -> {
                    if (callback != null) callback.onFailure(e.getMessage());
                });
    }

    private void recalculateEventRating(String eventId, OnOperationCallback callback) {
        db.collection(COL_EVENTS).document(eventId)
                .collection("reviews")
                .get()
                .addOnSuccessListener(snapshots -> {
                    double total = 0;
                    int count = snapshots.size();
                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        Long r = doc.getLong("rating");
                        if (r != null) total += r;
                    }
                    double avg = count > 0 ? Math.round((total / count) * 10.0) / 10.0 : 0.0;
                    db.collection(COL_EVENTS).document(eventId)
                            .update("rating", avg)
                            .addOnSuccessListener(v -> { if (callback != null) callback.onSuccess(); })
                            .addOnFailureListener(e -> { if (callback != null) callback.onFailure(e.getMessage()); });
                })
                .addOnFailureListener(e -> { if (callback != null) callback.onFailure(e.getMessage()); });
    }

    /** Deletes a review, removes it from the user's reviewedEventIds, and recalculates the rating. */
    public void deleteReview(String eventId, String reviewId, String studentId,
                             OnOperationCallback callback) {
        db.collection(COL_EVENTS).document(eventId)
                .collection("reviews").document(reviewId)
                .delete()
                .addOnSuccessListener(v ->
                        db.collection("users").document(studentId)
                                .update("reviewedEventIds", FieldValue.arrayRemove(eventId))
                                .addOnSuccessListener(v2 -> recalculateEventRating(eventId, callback))
                                .addOnFailureListener(e -> {
                                    if (callback != null) callback.onFailure(e.getMessage());
                                })
                )
                .addOnFailureListener(e -> {
                    if (callback != null) callback.onFailure(e.getMessage());
                });
    }

    /** Fetches all reviews for an event, ordered newest first. */
    public void getReviewsForEvent(String eventId, OnReviewsLoadedCallback callback) {
        db.collection(COL_EVENTS).document(eventId)
                .collection("reviews")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener(snapshots -> {
                    List<FirestoreReview> reviews = new ArrayList<>();
                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        FirestoreReview r = doc.toObject(FirestoreReview.class);
                        if (r != null) {
                            r.setId(doc.getId());
                            reviews.add(r);
                        }
                    }
                    callback.onSuccess(reviews);
                })
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    /**
     * Queries the users collection for students who have RSVPed to a given event.
     * Returns name + email pairs for display in the attendee list.
     */
    @SuppressWarnings("unchecked")
    public void getAttendeesForEvent(String eventId, OnAttendeesLoadedCallback callback) {
        db.collection("users")
                .whereArrayContains("rsvpedEventIds", eventId)
                .get()
                .addOnSuccessListener(snapshots -> {
                    List<AttendeeInfo> list = new ArrayList<>();
                    for (com.google.firebase.firestore.DocumentSnapshot doc : snapshots.getDocuments()) {
                        String name  = doc.getString("name");
                        if (name == null) name = doc.getString("Name");
                        if (name == null) name = "Unknown";

                        String email = doc.getString("email");
                        if (email == null) email = doc.getString("Email");
                        if (email == null) email = "";

                        List<String> attendedEventIds = (List<String>) doc.get("attendedEventIds");
                        boolean attended = attendedEventIds != null && attendedEventIds.contains(eventId);

                        list.add(new AttendeeInfo(doc.getId(), name, email, attended));
                    }
                    callback.onSuccess(list);
                })
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    // ── Delegate access ───────────────────────────────────────────────────────

    /**
     * Grants a student delegate access to an organiser account.
     * Looks up the student by email in the "users" collection, then writes
     * bidirectional records so both sides can query efficiently.
     */
    public void grantDelegateAccess(String orgUid, String orgName, String orgEmail,
                                    String department, String studentEmail,
                                    OnOperationCallback callback) {
        db.collection("users")
                .whereEqualTo("email", studentEmail)
                .limit(1)
                .get()
                .addOnSuccessListener(query -> {
                    if (query.isEmpty()) {
                        callback.onFailure("No student found with that email.");
                        return;
                    }
                    DocumentSnapshot doc   = query.getDocuments().get(0);
                    String studentUid  = doc.getId();
                    String studentName = doc.getString("name");
                    if (studentName == null) studentName = studentEmail.split("@")[0];

                    long now = System.currentTimeMillis();

                    Map<String, Object> delegateRecord = new HashMap<>();
                    delegateRecord.put("studentUid",  studentUid);
                    delegateRecord.put("studentName", studentName);
                    delegateRecord.put("email",       studentEmail);
                    delegateRecord.put("grantedAt",   now);

                    Map<String, Object> accessRecord = new HashMap<>();
                    accessRecord.put("orgUid",    orgUid);
                    accessRecord.put("orgName",   orgName);
                    accessRecord.put("orgEmail",  orgEmail);
                    accessRecord.put("department",department);
                    accessRecord.put("grantedAt", now);

                    WriteBatch batch = db.batch();
                    batch.set(db.collection(COL_ORGANISERS).document(orgUid)
                                    .collection("delegateStudents").document(studentUid),
                            delegateRecord);
                    batch.set(db.collection("users").document(studentUid)
                                    .collection("delegateAccess").document(orgUid),
                            accessRecord);
                    batch.commit()
                            .addOnSuccessListener(v -> callback.onSuccess())
                            .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
                })
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    /** Revokes a student's delegate access. */
    public void revokeDelegateAccess(String orgUid, String studentUid,
                                     OnOperationCallback callback) {
        WriteBatch batch = db.batch();
        batch.delete(db.collection(COL_ORGANISERS).document(orgUid)
                .collection("delegateStudents").document(studentUid));
        batch.delete(db.collection("users").document(studentUid)
                .collection("delegateAccess").document(orgUid));
        batch.commit()
                .addOnSuccessListener(v -> callback.onSuccess())
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    /** Lists all students granted access to a given organiser account. */
    public void getDelegateStudents(String orgUid, OnDelegateStudentsCallback callback) {
        db.collection(COL_ORGANISERS).document(orgUid)
                .collection("delegateStudents")
                .get()
                .addOnSuccessListener(query -> {
                    List<Map<String, Object>> list = new ArrayList<>();
                    for (DocumentSnapshot doc : query.getDocuments()) {
                        Map<String, Object> m = new HashMap<>(doc.getData() != null
                                ? doc.getData() : new HashMap<>());
                        m.put("studentUid", doc.getId());
                        list.add(m);
                    }
                    callback.onSuccess(list);
                })
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    /** Lists all organiser accounts a given student has been granted access to. */
    public void getDelegateOrganisers(String studentUid, OnDelegateOrganisersCallback callback) {
        db.collection("users").document(studentUid)
                .collection("delegateAccess")
                .get()
                .addOnSuccessListener(query -> {
                    List<Map<String, Object>> list = new ArrayList<>();
                    for (DocumentSnapshot doc : query.getDocuments()) {
                        Map<String, Object> m = new HashMap<>(doc.getData() != null
                                ? doc.getData() : new HashMap<>());
                        m.put("orgUid", doc.getId());
                        list.add(m);
                    }
                    callback.onSuccess(list);
                })
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    // ── Admin Notifications ───────────────────────────────────────────────────

    public void sendAdminNotification(String department, Map<String, Object> data, OnWriteCallback callback) {
        db.collection("admin_notifications")
                .document(department)
                .collection("items")
                .add(data)
                .addOnSuccessListener(ref -> { if (callback != null) callback.onSuccess(ref.getId()); })
                .addOnFailureListener(e -> { if (callback != null) callback.onFailure(e.getMessage()); });
    }

    public ListenerRegistration listenToAdminNotifications(String department, OnOrganiserNotificationsCallback callback) {
        return db.collection("admin_notifications")
                .document(department)
                .collection("items")
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) { callback.onFailure(error.getMessage()); return; }
                    if (snapshots == null) { callback.onSuccess(new ArrayList<>()); return; }
                    List<Map<String, Object>> list = new ArrayList<>();
                    for (com.google.firebase.firestore.DocumentSnapshot doc : snapshots.getDocuments()) {
                        Map<String, Object> item = doc.getData();
                        if (item != null) {
                            item.put("id", doc.getId());
                            list.add(item);
                        }
                    }
                    list.sort((a, b) -> {
                        Long tA = (Long) a.get("sentAt");
                        Long tB = (Long) b.get("sentAt");
                        if (tA == null) tA = 0L;
                        if (tB == null) tB = 0L;
                        return Long.compare(tB, tA);
                    });
                    callback.onSuccess(list);
                });
    }
}
