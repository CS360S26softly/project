package com.softly.eventify.service;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.softly.eventify.model.FirestoreStall;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Repository for Firestore stall operations.
 *
 * Collection: stalls/ — stall documents keyed by auto-generated Firestore ID
 */
public class FirestoreStallRepository {

    private static final String COL_STALLS = "stalls";

    // ── Callback interfaces ───────────────────────────────────────────────────

    public interface OnStallsLoadedCallback {
        void onSuccess(List<FirestoreStall> stalls);
        void onFailure(String message);
    }

    public interface OnStallLoadedCallback {
        void onSuccess(FirestoreStall stall);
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

    // ── Singleton ─────────────────────────────────────────────────────────────

    private static FirestoreStallRepository instance;
    private final FirebaseFirestore db;

    private FirestoreStallRepository() {
        db = FirebaseFirestore.getInstance();
    }

    public static FirestoreStallRepository getInstance() {
        if (instance == null) {
            instance = new FirestoreStallRepository();
        }
        return instance;
    }

    // ── Reads ─────────────────────────────────────────────────────────────────

    /**
     * Real-time listener for all stalls — used by the admin stall requests screen.
     * Returns a {@link ListenerRegistration} that the caller must remove in onDestroy.
     */
    public ListenerRegistration listenToAllStalls(OnStallsLoadedCallback callback) {
        return db.collection(COL_STALLS)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) { callback.onFailure(error.getMessage()); return; }
                    if (snapshots == null) { callback.onSuccess(new ArrayList<>()); return; }
                    List<FirestoreStall> stalls = new ArrayList<>();
                    for (com.google.firebase.firestore.DocumentSnapshot doc : snapshots.getDocuments()) {
                        FirestoreStall stall = doc.toObject(FirestoreStall.class);
                        if (stall != null) {
                            stall.setId(doc.getId());
                            stalls.add(stall);
                        }
                    }
                    callback.onSuccess(stalls);
                });
    }

    /** Real-time listener for all stalls belonging to a specific department — admin portal. */
    public ListenerRegistration listenToAllStallsByDepartment(String department, OnStallsLoadedCallback callback) {
        return db.collection(COL_STALLS)
                .whereEqualTo("department", department)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) { callback.onFailure(error.getMessage()); return; }
                    if (snapshots == null) { callback.onSuccess(new ArrayList<>()); return; }
                    List<FirestoreStall> stalls = new ArrayList<>();
                    for (com.google.firebase.firestore.DocumentSnapshot doc : snapshots.getDocuments()) {
                        FirestoreStall stall = doc.toObject(FirestoreStall.class);
                        if (stall != null) {
                            stall.setId(doc.getId());
                            stalls.add(stall);
                        }
                    }
                    callback.onSuccess(stalls);
                });
    }

    /**
     * Real-time listener for all stalls belonging to the given organiser.
     * Returns a {@link ListenerRegistration} that the caller must remove in onDestroyView.
     */
    public ListenerRegistration listenToOrganiserStalls(String organiserUid, OnStallsLoadedCallback callback) {
        return db.collection(COL_STALLS)
                .whereEqualTo("organiserUid", organiserUid)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) { callback.onFailure(error.getMessage()); return; }
                    if (snapshots == null) { callback.onSuccess(new ArrayList<>()); return; }
                    List<FirestoreStall> stalls = new ArrayList<>();
                    for (com.google.firebase.firestore.DocumentSnapshot doc : snapshots.getDocuments()) {
                        FirestoreStall stall = doc.toObject(FirestoreStall.class);
                        if (stall != null) {
                            stall.setId(doc.getId());
                            stalls.add(stall);
                        }
                    }
                    callback.onSuccess(stalls);
                });
    }

    /**
     * Real-time listener for APPROVED stalls. The caller filters for today client-side
     * using {@link FirestoreStall#isTodayStall()} to avoid a composite Firestore index.
     */
    public ListenerRegistration listenToApprovedStalls(OnStallsLoadedCallback callback) {
        return db.collection(COL_STALLS)
                .whereEqualTo("status", "APPROVED")
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) { callback.onFailure(error.getMessage()); return; }
                    if (snapshots == null) { callback.onSuccess(new ArrayList<>()); return; }
                    List<FirestoreStall> stalls = new ArrayList<>();
                    for (com.google.firebase.firestore.DocumentSnapshot doc : snapshots.getDocuments()) {
                        FirestoreStall stall = doc.toObject(FirestoreStall.class);
                        if (stall != null) {
                            stall.setId(doc.getId());
                            stalls.add(stall);
                        }
                    }
                    callback.onSuccess(stalls);
                });
    }

    /** Fetches a single stall by its Firestore document ID. */
    public void getStallById(String stallId, OnStallLoadedCallback callback) {
        db.collection(COL_STALLS).document(stallId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.exists()) {
                        callback.onFailure("Stall not found.");
                        return;
                    }
                    FirestoreStall stall = snapshot.toObject(FirestoreStall.class);
                    if (stall == null) {
                        callback.onFailure("Failed to load stall.");
                        return;
                    }
                    stall.setId(snapshot.getId());
                    callback.onSuccess(stall);
                })
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    // ── Writes ────────────────────────────────────────────────────────────────

    /** Creates a new stall document. The Firestore auto-generated ID is returned in the callback. */
    public void createStall(Map<String, Object> data, OnWriteCallback callback) {
        db.collection(COL_STALLS)
                .add(data)
                .addOnSuccessListener(ref -> {
                    // Send admin notification
                    String dept = (String) data.get("department");
                    if (dept != null) {
                        Map<String, Object> notif = new HashMap<>();
                        notif.put("type", "NEW_STALL");
                        notif.put("title", data.get("stallName"));
                        notif.put("organiserName", data.get("organiserName"));
                        notif.put("message", "New stall request submitted by " + data.get("organiserName") + ".");
                        notif.put("requestId", ref.getId());
                        notif.put("sentAt", System.currentTimeMillis());
                        FirestoreEventRepository.getInstance().sendAdminNotification(dept, notif, null);
                    }
                    callback.onSuccess(ref.getId());
                })
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    /** Updates specific fields of an existing stall document. */
    public void updateStall(String stallId, Map<String, Object> updates, OnWriteCallback callback) {
        db.collection(COL_STALLS).document(stallId)
                .update(updates)
                .addOnSuccessListener(v -> callback.onSuccess(stallId))
                .addOnFailureListener(e -> callback.onFailure(e.getMessage()));
    }

    /** Convenience: update only the status field of a stall. */
    public void updateStallStatus(String stallId, String newStatus, OnOperationCallback callback) {
        Map<String, Object> update = new HashMap<>();
        update.put("status", newStatus);
        db.collection(COL_STALLS).document(stallId)
                .update(update)
                .addOnSuccessListener(v -> { if (callback != null) callback.onSuccess(); })
                .addOnFailureListener(e -> { if (callback != null) callback.onFailure(e.getMessage()); });
    }

    // ── Organiser notifications ───────────────────────────────────────────────

    private static final String COL_ORGANISER_NOTIFS = "organiser_notifications";

    public interface OnOrganiserNotifsCallback {
        void onSuccess(List<OrganiserNotifItem> items);
        void onFailure(String message);
    }

    /** Lightweight data holder for a single organiser notification row. */
    public static class OrganiserNotifItem {
        public final String id;
        public final String stallName;
        public final String message;
        public final long   sentAt;

        public OrganiserNotifItem(String id, String stallName, String message, long sentAt) {
            this.id        = id;
            this.stallName = stallName;
            this.message   = message;
            this.sentAt    = sentAt;
        }

        public String getFormattedDate() {
            if (sentAt <= 0) return "";
            return new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(new Date(sentAt));
        }
    }

    /** Writes an approval notification to the organiser's private notifications collection. */
    public void sendOrganiserNotification(String organiserUid, String stallId, String stallName,
                                          OnOperationCallback callback) {
        Map<String, Object> data = new HashMap<>();
        data.put("organiserUid", organiserUid);
        data.put("stallId",      stallId);
        data.put("stallName",    stallName);
        data.put("message",      "Your stall \"" + stallName + "\" has been approved and is now live!");
        data.put("type",         "STALL_APPROVED");
        data.put("sentAt",       System.currentTimeMillis());
        db.collection(COL_ORGANISER_NOTIFS)
                .add(data)
                .addOnSuccessListener(v -> { if (callback != null) callback.onSuccess(); })
                .addOnFailureListener(e -> { if (callback != null) callback.onFailure(e.getMessage()); });
    }

    /** Real-time listener for all notifications belonging to the given organiser, newest-first. */
    public ListenerRegistration listenToOrganiserNotifications(String organiserUid,
                                                               OnOrganiserNotifsCallback callback) {
        return db.collection(COL_ORGANISER_NOTIFS)
                .whereEqualTo("organiserUid", organiserUid)
                .addSnapshotListener((snapshots, error) -> {
                    if (error != null) { callback.onFailure(error.getMessage()); return; }
                    if (snapshots == null) { callback.onSuccess(new ArrayList<>()); return; }
                    List<OrganiserNotifItem> list = new ArrayList<>();
                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        String stallName = doc.getString("stallName");
                        String message   = doc.getString("message");
                        Long   sentAtVal = doc.getLong("sentAt");
                        long   sentAt    = sentAtVal != null ? sentAtVal : 0L;
                        list.add(new OrganiserNotifItem(doc.getId(), stallName, message, sentAt));
                    }
                    // Sort newest-first client-side to avoid requiring a composite Firestore index
                    list.sort((a, b) -> Long.compare(b.sentAt, a.sentAt));
                    callback.onSuccess(list);
                });
    }
}
