package com.softly.eventify.admin;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Persists the set of notification IDs that the admin has already seen,
 * so the unread badge count survives app restarts.
 */
public class AdminNotificationPrefs {

    private static final String PREFS_NAME = "admin_notification_prefs";
    private static final String KEY_READ   = "read_ids";

    /** Marks all given notifications as read. */
    public static void markAllRead(Context ctx, List<Map<String, Object>> notifications) {
        Set<String> readIds = getReadIds(ctx);
        for (Map<String, Object> n : notifications) {
            String id = (String) n.get("id");
            if (id != null) readIds.add(id);
        }
        saveReadIds(ctx, readIds);
    }

    /** Returns the number of notifications not yet seen by this admin. */
    public static int countUnread(Context ctx, List<Map<String, Object>> notifications) {
        Set<String> readIds = getReadIds(ctx);
        int count = 0;
        for (Map<String, Object> n : notifications) {
            String id = (String) n.get("id");
            if (id != null && !readIds.contains(id)) count++;
        }
        return count;
    }

    /** Returns true if the given notification has not been read yet. */
    public static boolean isUnread(Context ctx, String notificationId) {
        return notificationId != null && !getReadIds(ctx).contains(notificationId);
    }

    // ── Internal helpers ──────────────────────────────────────────────────────

    private static Set<String> getReadIds(Context ctx) {
        SharedPreferences prefs = ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return new HashSet<>(prefs.getStringSet(KEY_READ, new HashSet<>()));
    }

    private static void saveReadIds(Context ctx, Set<String> ids) {
        ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putStringSet(KEY_READ, ids)
                .apply();
    }
}
