package com.localpro.localproandroid.utils;

import android.content.SharedPreferences;

import org.junit.Before;
import org.junit.Test;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class SessionManagerTest {

    private InMemoryPrefs prefs;

    @Before
    public void setUp() {
        SessionManager.resetUnauthorizedGuard();
        prefs = new InMemoryPrefs();
        prefs.edit()
                .putString("auth_token", "jwt-token-123")
                .putString("user_role", "provider")
                .putString("user_id", "user42")
                .putString("provider_email", "pro@example.com")
                .putString("provider_name", "Kamal")
                .putString("customer_name", "Kamal")
                .putString("provider_phone", "+94771234567")
                .putString("provider_category", "plumbing")
                .putString("provider_categories", "Plumbing")
                .putString("provider_bio", "Experienced plumber")
                .putBoolean("is_onboarded_user42", true)
                .putString("verification_status_user42", "PENDING")
                .putString("onboarding_draft_user42_experience", "5")
                .putString("onboarding_draft_user42_areas", "[\"Colombo\"]")
                .putString("onboarding_draft_other99_experience", "2")
                .putString("fcm_token", "device-fcm-xyz")
                .apply();
    }

    @Test
    public void clearSession_removesAllUserKeys_andKeepsDraft() {
        SessionManager.clearSession(prefs);

        assertNull(prefs.getString("auth_token", null));
        assertNull(prefs.getString("user_role", null));
        assertNull(prefs.getString("user_id", null));
        assertNull(prefs.getString("provider_email", null));
        assertNull(prefs.getString("provider_name", null));
        assertNull(prefs.getString("customer_name", null));
        assertNull(prefs.getString("provider_phone", null));
        assertNull(prefs.getString("provider_category", null));
        assertNull(prefs.getString("provider_categories", null));
        assertNull(prefs.getString("provider_bio", null));
        assertFalse(prefs.contains("is_onboarded_user42"));
        assertFalse(prefs.contains("verification_status_user42"));

        // Draft and device FCM token remain preserved on normal logout
        assertEquals("5", prefs.getString("onboarding_draft_user42_experience", null));
        assertEquals("[\"Colombo\"]", prefs.getString("onboarding_draft_user42_areas", null));
        assertEquals("device-fcm-xyz", prefs.getString("fcm_token", null));
    }

    @Test
    public void clearSessionAndUserDraft_removesUserDraft_whenAccountDeleted() {
        SessionManager.clearSessionAndUserDraft(prefs, "user42");

        assertNull(prefs.getString("auth_token", null));
        assertFalse(prefs.contains("onboarding_draft_user42_experience"));
        assertFalse(prefs.contains("onboarding_draft_user42_areas"));
        assertEquals("2", prefs.getString("onboarding_draft_other99_experience", null));
    }

    @Test
    public void unauthorizedGuard_triggersOnce_untilReset() {
        assertFalse(SessionManager.isUnauthorizedGuardActive());
        assertTrue(SessionManager.tryAcquireUnauthorizedGuard());
        assertTrue(SessionManager.isUnauthorizedGuardActive());
        assertFalse(SessionManager.tryAcquireUnauthorizedGuard());

        SessionManager.resetUnauthorizedGuard();
        assertFalse(SessionManager.isUnauthorizedGuardActive());
        assertTrue(SessionManager.tryAcquireUnauthorizedGuard());
    }

    @Test
    public void shouldHandleUnauthorized_skipsLoginRegister_andMissingSession() {
        assertFalse(SessionManager.shouldHandleUnauthorized("/api/auth/login", false, false));
        assertFalse(SessionManager.shouldHandleUnauthorized("/api/auth/login", true, true));
        assertFalse(SessionManager.shouldHandleUnauthorized("/api/auth/register", true, true));
        assertFalse(SessionManager.shouldHandleUnauthorized("/api/auth/profile", false, true));
        assertFalse(SessionManager.shouldHandleUnauthorized("/api/auth/profile", true, false));

        assertTrue(SessionManager.shouldHandleUnauthorized("/api/auth/profile", true, true));
        assertTrue(SessionManager.shouldHandleUnauthorized("/api/auth/onboarding", true, true));

        assertTrue(SessionManager.isAccountDeletedError("{\"message\":\"The user belonging to this token no longer exists.\"}"));
        assertFalse(SessionManager.isAccountDeletedError("{\"message\":\"Not authorized, token failed!\"}"));
    }

    private static final class InMemoryPrefs implements SharedPreferences {
        private final Map<String, Object> data = new HashMap<>();

        @Override public Map<String, ?> getAll() { return new HashMap<>(data); }
        @Override public String getString(String key, String defValue) {
            Object v = data.get(key);
            return v instanceof String ? (String) v : defValue;
        }
        @Override @SuppressWarnings("unchecked")
        public Set<String> getStringSet(String key, Set<String> defValues) {
            Object v = data.get(key);
            return v instanceof Set ? (Set<String>) v : defValues;
        }
        @Override public int getInt(String key, int defValue) { return data.containsKey(key) ? (Integer) data.get(key) : defValue; }
        @Override public long getLong(String key, long defValue) { return data.containsKey(key) ? (Long) data.get(key) : defValue; }
        @Override public float getFloat(String key, float defValue) { return data.containsKey(key) ? (Float) data.get(key) : defValue; }
        @Override public boolean getBoolean(String key, boolean defValue) { return data.containsKey(key) ? (Boolean) data.get(key) : defValue; }
        @Override public boolean contains(String key) { return data.containsKey(key); }
        @Override public void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener l) {}
        @Override public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener l) {}
        @Override public Editor edit() {
            return new Editor() {
                private final Map<String, Object> adds = new HashMap<>();
                private final Set<String> removals = new HashSet<>();
                private boolean clearAll = false;

                @Override public Editor putString(String k, String v) { adds.put(k, v); return this; }
                @Override public Editor putStringSet(String k, Set<String> v) { adds.put(k, v); return this; }
                @Override public Editor putInt(String k, int v) { adds.put(k, v); return this; }
                @Override public Editor putLong(String k, long v) { adds.put(k, v); return this; }
                @Override public Editor putFloat(String k, float v) { adds.put(k, v); return this; }
                @Override public Editor putBoolean(String k, boolean v) { adds.put(k, v); return this; }
                @Override public Editor remove(String k) { removals.add(k); return this; }
                @Override public Editor clear() { clearAll = true; return this; }
                @Override public boolean commit() { apply(); return true; }
                @Override public void apply() {
                    if (clearAll) data.clear();
                    for (String k : removals) data.remove(k);
                    data.putAll(adds);
                }
            };
        }
    }
}
