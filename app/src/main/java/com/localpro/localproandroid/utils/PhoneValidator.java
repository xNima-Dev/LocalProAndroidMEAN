package com.localpro.localproandroid.utils;

import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.Selection;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;

import com.google.android.material.textfield.TextInputLayout;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Shared Sri Lankan mobile phone validation, cleaning, live formatting, and E.164 utility.
 */
public final class PhoneValidator {

    public static final long DEBOUNCE_DELAY_MS = 500L;
    public static final int LOCAL_DIGIT_COUNT = 9;
    public static final String COUNTRY_CODE = "+94";

    public static final String ERROR_REQUIRED = "Phone number is required";
    public static final String ERROR_INVALID_PREFIX = "Enter a valid Sri Lankan mobile number (70-72, 74-78)";
    public static final String ERROR_INVALID_LENGTH = "Phone number must be 9 digits";

    private static final Set<String> VALID_PREFIXES = new HashSet<>(Arrays.asList(
            "70", "71", "72", "74", "75", "76", "77", "78"
    ));

    private static final Map<EditText, FieldAttachment> ATTACHMENTS = new WeakHashMap<>();

    private PhoneValidator() {}

    /**
     * Strips spaces, dashes, +94/0 prefixes, and non-digits, capping at 9 local digits.
     */
    public static String normalizeDigits(String raw) {
        if (raw == null) {
            return "";
        }

        String compact = raw.trim().replaceAll("[\\s()-]", "");
        boolean hadPlus94 = compact.startsWith("+94");
        String digits = compact.replaceAll("[^0-9]", "");

        if (hadPlus94 && digits.startsWith("94")) {
            digits = digits.substring(2);
        } else if (digits.startsWith("94") && digits.length() >= 11) {
            digits = digits.substring(2);
        }

        while (digits.startsWith("0")) {
            digits = digits.substring(1);
        }

        if (digits.length() > LOCAL_DIGIT_COUNT) {
            digits = digits.substring(0, LOCAL_DIGIT_COUNT);
        }

        return digits;
    }

    /**
     * Formats cleaned local digits as "XX XXX XXXX".
     */
    public static String formatLocal(String raw) {
        String digits = normalizeDigits(raw);
        int len = digits.length();
        if (len <= 2) {
            return digits;
        }
        if (len <= 5) {
            return digits.substring(0, 2) + " " + digits.substring(2);
        }
        return digits.substring(0, 2) + " " + digits.substring(2, 5) + " " + digits.substring(5);
    }

    /**
     * Returns true when cleaned input is 9 digits starting with a valid Sri Lankan mobile prefix.
     */
    public static boolean isValid(String raw) {
        String digits = normalizeDigits(raw);
        return digits.length() == LOCAL_DIGIT_COUNT && hasValidPrefix(digits);
    }

    /**
     * Returns a validation error message for empty/invalid input, or null when valid.
     */
    public static String getError(String raw) {
        String digits = normalizeDigits(raw);
        if (digits.isEmpty()) {
            return ERROR_REQUIRED;
        }
        if (digits.length() >= 2 && !hasValidPrefix(digits)) {
            return ERROR_INVALID_PREFIX;
        }
        if (digits.length() != LOCAL_DIGIT_COUNT) {
            return ERROR_INVALID_LENGTH;
        }
        return null;
    }

    /**
     * Converts a valid phone input to E.164 format (+94771234567), or returns null if invalid.
     */
    public static String toE164(String raw) {
        String digits = normalizeDigits(raw);
        if (digits.length() != LOCAL_DIGIT_COUNT || !hasValidPrefix(digits)) {
            return null;
        }
        return COUNTRY_CODE + digits;
    }

    private static boolean hasValidPrefix(String digits) {
        if (digits == null || digits.length() < 2) {
            return false;
        }
        return VALID_PREFIXES.contains(digits.substring(0, 2));
    }

    public static void attach(EditText phoneField) {
        attach(phoneField, null);
    }

    /**
     * Attaches live cleaning/spacing, 500ms debounced validation, instant clear, and blur check.
     */
    public static void attach(EditText phoneField, TextInputLayout phoneLayout) {
        if (phoneField == null) {
            return;
        }

        FieldAttachment existing = ATTACHMENTS.remove(phoneField);
        if (existing != null) {
            existing.detach();
        }

        FieldAttachment attachment = new FieldAttachment(phoneField, phoneLayout);
        ATTACHMENTS.put(phoneField, attachment);
        attachment.bind();
    }

    public static boolean validate(EditText phoneField) {
        return validate(phoneField, null);
    }

    /**
     * Cancels pending debounce, validates immediately, sets/clears field error, and focuses if invalid.
     */
    public static boolean validate(EditText phoneField, TextInputLayout phoneLayout) {
        if (phoneField == null) {
            return false;
        }

        FieldAttachment attachment = ATTACHMENTS.get(phoneField);
        if (attachment != null) {
            attachment.cancelPending();
        }

        String text = phoneField.getText() != null ? phoneField.getText().toString() : "";
        String error = getError(text);
        applyError(phoneField, phoneLayout, error);

        if (error != null) {
            phoneField.requestFocus();
            return false;
        }
        return true;
    }

    private static void applyError(EditText phoneField, TextInputLayout phoneLayout, String error) {
        if (phoneLayout != null) {
            if (error != null) {
                phoneLayout.setErrorEnabled(true);
                phoneLayout.setError(error);
            } else {
                phoneLayout.setError(null);
                phoneLayout.setErrorEnabled(false);
            }
        } else {
            phoneField.setError(error);
        }
    }

    private static int findCursorPositionForDigitCount(String formatted, int targetDigits) {
        if (targetDigits <= 0) {
            return 0;
        }
        int seenDigits = 0;
        for (int i = 0; i < formatted.length(); i++) {
            if (Character.isDigit(formatted.charAt(i))) {
                seenDigits++;
                if (seenDigits == targetDigits) {
                    return i + 1;
                }
            }
        }
        return formatted.length();
    }

    private static final class FieldAttachment {
        private final EditText phoneField;
        private final TextInputLayout phoneLayout;
        private final Handler handler = new Handler(Looper.getMainLooper());
        private final Runnable validateRunnable;
        private final TextWatcher textWatcher;
        private final View.OnFocusChangeListener focusChangeListener;
        private final View.OnAttachStateChangeListener attachStateChangeListener;
        private boolean isUpdating = false;
        private int pendingBackspaceDigitIndex = -1;

        FieldAttachment(EditText phoneField, TextInputLayout phoneLayout) {
            this.phoneField = phoneField;
            this.phoneLayout = phoneLayout;
            this.validateRunnable = () -> {
                String current = phoneField.getText() != null ? phoneField.getText().toString() : "";
                applyError(phoneField, phoneLayout, getError(current));
            };

            this.textWatcher = new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                    if (!isUpdating && s != null && count == 1 && after == 0
                            && start > 0 && start < s.length() && s.charAt(start) == ' ') {
                        pendingBackspaceDigitIndex = start - 1;
                    } else if (!isUpdating) {
                        pendingBackspaceDigitIndex = -1;
                    }
                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {}

                @Override
                public void afterTextChanged(Editable s) {
                    if (isUpdating || s == null) {
                        return;
                    }

                    cancelPending();

                    if (pendingBackspaceDigitIndex >= 0 && pendingBackspaceDigitIndex < s.length()) {
                        int digitIndex = pendingBackspaceDigitIndex;
                        pendingBackspaceDigitIndex = -1;
                        isUpdating = true;
                        s.delete(digitIndex, digitIndex + 1);
                        isUpdating = false;
                    } else {
                        pendingBackspaceDigitIndex = -1;
                    }

                    String raw = s.toString();
                    String formatted = formatLocal(raw);
                    if (!formatted.equals(raw)) {
                        int selectionEnd = Math.max(0, Math.min(phoneField.getSelectionEnd(), raw.length()));
                        String rawBeforeCursor = raw.substring(0, selectionEnd);
                        int digitsBeforeCursor = normalizeDigits(rawBeforeCursor).length();
                        int newCursor = findCursorPositionForDigitCount(formatted, digitsBeforeCursor);

                        isUpdating = true;
                        s.replace(0, s.length(), formatted);
                        Selection.setSelection(s, Math.min(newCursor, s.length()));
                        isUpdating = false;
                    }

                    if (isValid(formatted)) {
                        applyError(phoneField, phoneLayout, null);
                    } else {
                        handler.postDelayed(validateRunnable, DEBOUNCE_DELAY_MS);
                    }
                }
            };

            this.focusChangeListener = (v, hasFocus) -> {
                if (!hasFocus) {
                    cancelPending();
                    String current = phoneField.getText() != null ? phoneField.getText().toString() : "";
                    applyError(phoneField, phoneLayout, getError(current));
                }
            };

            this.attachStateChangeListener = new View.OnAttachStateChangeListener() {
                @Override
                public void onViewAttachedToWindow(View v) {}

                @Override
                public void onViewDetachedFromWindow(View v) {
                    cancelPending();
                }
            };
        }

        void bind() {
            phoneField.addTextChangedListener(textWatcher);
            phoneField.setOnFocusChangeListener(focusChangeListener);
            phoneField.addOnAttachStateChangeListener(attachStateChangeListener);
        }

        void detach() {
            cancelPending();
            phoneField.removeTextChangedListener(textWatcher);
            phoneField.setOnFocusChangeListener(null);
            phoneField.removeOnAttachStateChangeListener(attachStateChangeListener);
        }

        void cancelPending() {
            handler.removeCallbacks(validateRunnable);
        }
    }
}
