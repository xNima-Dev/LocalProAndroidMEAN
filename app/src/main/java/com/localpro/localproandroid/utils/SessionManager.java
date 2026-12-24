package com.localpro.localproandroid.utils;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import com.localpro.localproandroid.views.MainActivity;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Centralizes session persistence clearing, unauthorized-redirect deduplication,
 * and clean navigation back to the Login screen.
 */
public final class SessionManager {

    public static final String PREFS_NAME = "LocalProPrefs";
    public static final String MESSAGE_SESSION_EXPIRED = "Your session has expired. Please log in again.";

    private static final String KEY_AUTH_TOKEN = "auth_token";
    private static final String KEY_USER_ID = "user_id";
    private static final String PREFIX_IS_ONBOARDED = "is_onboarded_";
    private static final String PREFIX_VERIFICATION_STATUS = "verification_status_";
    private static final String PREFIX_ONBOARDING_DRAFT = "onboarding_draft_";

    private static final Set<String> FIXED_USER_KEYS = Collections.unmodifiableSet(new HashSet<>(Arrays.asList(
            KEY_AUTH_TOKEN,
            "user_role",
            KEY_USER_ID,
            "provider_email",
            "provider_name",
            "customer_name",
            "provider_phone",
            "provider_category",
            "provider_categories",
            "provider_bio"
    )));

    private static final AtomicBoolean UNAUTHORIZED_HANDLED = new AtomicBoolean(false);

    private SessionManager() {}

    public static SharedPreferences getPrefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static String getAuthToken(Context context) {
        if (context == null) return null;
        return getPrefs(context).getString(KEY_AUTH_TOKEN, null);
    }

    public static boolean hasAuthToken(Context context) {
        String token = getAuthToken(context);
        return token != null && !token.trim().isEmpty();
    }

    public static String getUserId(Context context) {
        if (context == null) return null;
        return getPrefs(context).getString(KEY_USER_ID, null);
    }

    /**
     * Clears all user-specific session data while preserving onboarding drafts.
     */
    public static void clearSession(Context context) {
        if (context == null) return;
        clearSession(getPrefs(context));
    }

    /**
     * Clears all user-specific session data AND removes the given user's onboarding draft
     * (used when the backend reports that the account no longer exists).
     */
    public static void clearSessionAndUserDraft(Context context, String userId) {
        if (context == null) return;
        clearSessionAndUserDraft(getPrefs(context), userId);
    }

    public static void clearSession(SharedPreferences prefs) {
        clearInternal(prefs, false, null);
    }

    public static void clearSessionAndUserDraft(SharedPreferences prefs, String userId) {
        clearInternal(prefs, true, userId);
    }

    private static void clearInternal(SharedPreferences prefs, boolean clearDraftForUser, String explicitUserId) {
        if (prefs == null) {
            return;
        }
        String targetUserId = explicitUserId;
        if (targetUserId == null || targetUserId.trim().isEmpty()) {
            targetUserId = prefs.getString(KEY_USER_ID, null);
        }

        SharedPreferences.Editor editor = prefs.edit();
        for (String key : FIXED_USER_KEYS) {
            editor.remove(key);
        }

        Map<String, ?> allEntries = prefs.getAll();
        if (allEntries != null) {
            String draftPrefix = (clearDraftForUser && targetUserId != null && !targetUserId.trim().isEmpty())
                    ? PREFIX_ONBOARDING_DRAFT + targetUserId.trim() + "_"
                    : null;

            for (String key : allEntries.keySet()) {
                if (key == null) continue;
                if (key.startsWith(PREFIX_IS_ONBOARDED) || key.startsWith(PREFIX_VERIFICATION_STATUS)) {
                    editor.remove(key);
                } else if (draftPrefix != null && key.startsWith(draftPrefix)) {
                    editor.remove(key);
                }
            }
        }
        editor.apply();
    }

    /**
     * Ensures simultaneous 401 failures only trigger one logout + redirect.
     */
    public static boolean tryAcquireUnauthorizedGuard() {
        return UNAUTHORIZED_HANDLED.compareAndSet(false, true);
    }

    public static boolean isUnauthorizedGuardActive() {
        return UNAUTHORIZED_HANDLED.get();
    }

    /**
     * Resets the 401 deduplication guard whenever the user reaches the login form
     * (fresh app start, explicit logout, session-expiry landing, or fresh login/register).
     */
    public static void resetUnauthorizedGuard() {
        UNAUTHORIZED_HANDLED.set(false);
    }

    /**
     * Returns true when a 401 should trigger session expiry handling (skips login and register).
     */
    public static boolean shouldHandleUnauthorized(String encodedPath, boolean hadBearerAuth, boolean hasSavedToken) {
        if (!hadBearerAuth || !hasSavedToken) {
            return false;
        }
        if (encodedPath == null) {
            return true;
        }
        String lower = encodedPath.toLowerCase(Locale.ROOT);
        return !lower.endsWith("/api/auth/login") && !lower.endsWith("/api/auth/register");
    }

    /**
     * Returns true when the backend 401 error body indicates the user record was deleted.
     */
    public static boolean isAccountDeletedError(String errorBodyText) {
        if (errorBodyText == null) {
            return false;
        }
        return errorBodyText.toLowerCase(Locale.ROOT).contains("no longer exists");
    }

    /**
     * Logs out cleanly: clears session (keeping drafts), resets the 401 guard,
     * and opens MainActivity with a fresh back stack.
     */
    public static void logoutAndNavigateToLogin(Context context) {
        if (context == null) return;
        clearSession(context);
        resetUnauthorizedGuard();
        navigateToLogin(context);
    }

    public static void navigateToLogin(Context context) {
        if (context == null) return;
        Context appContext = context.getApplicationContext();
        Intent intent = new Intent(appContext, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        appContext.startActivity(intent);
    }
}
