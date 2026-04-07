const { onDocumentUpdated } = require("firebase-functions/v2/firestore");
const admin = require("firebase-admin");

admin.initializeApp();

exports.notifyStudentsOnEventApproval = onDocumentUpdated("events/{eventId}", async (event) => {
    const oldValue = event.data.before.data();
    const newValue = event.data.after.data();

    if (!oldValue || !newValue) return;

    // Trigger only when status moves to APPROVED
    if (oldValue.status !== "APPROVED" && newValue.status === "APPROVED") {
        
        const eventTitle = newValue.title || "A new event";
        const eventId = event.params.eventId;
        const organiserUid = newValue.organiserUid;

        // ─── 1. MESSAGE STRINGS ───
        const studentHeading = "New Event Announced! 🚀";
        const studentBody = `${eventTitle} is now live! Open Eventify to grab your spot.`;

        const organiserHeading = "Event Approved ✅";
        const organiserBody = `Your "${eventTitle}" event was officially approved by the CCA.`;

        try {
            // ─── 2. PUSH NOTIFICATION (System Tray) ───
            // These keys (title/body) MUST stay as they are for the phone OS to read them
            await admin.messaging().send({
                notification: { 
                    title: studentHeading, 
                    body: studentBody 
                },
                topic: "all_events"
            });

            // ─── 3. STUDENT INBOX RECORD (In-App List) ───
            // These keys MUST match FirestoreNotification.java exactly
            await admin.firestore().collection("notifications").add({
                eventTitle: studentHeading, // Maps to getEventTitle()
                message: studentBody,       // Maps to getMessage()
                eventId: eventId,
                sentAt: Date.now(),
                type: "ANNOUNCEMENT"
            });

            // ─── 4. ORGANISER INBOX RECORD ───
            if (organiserUid) {
                await admin.firestore()
                    .collection("organisers")
                    .doc(organiserUid)
                    .collection("notifications")
                    .add({
                        eventTitle: organiserHeading,
                        message: organiserBody,
                        eventId: eventId,
                        sentAt: Date.now(),
                        type: "UPDATE"
                    });
            }
            
            console.log(`Notification pipeline successful for: ${eventTitle}`);
        } catch (error) {
            console.error("Error in notification pipeline:", error);
        }
    }
});