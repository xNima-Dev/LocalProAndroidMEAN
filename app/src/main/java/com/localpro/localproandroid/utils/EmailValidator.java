package com.localpro.localproandroid.utils;

import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.regex.Pattern;

/**
 * Shared email validation utility and live EditText validation binder.
 */
public final class EmailValidator {

    public static final long DEBOUNCE_DELAY_MS = 500L;
    public static final String ERROR_REQUIRED = "Email is required";
    public static final String ERROR_INVALID = "Please enter a valid email address";

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9+_-]+(\\.[A-Za-z0-9+_-]+)*@"
                    + "([A-Za-z0-9]([A-Za-z0-9-]*[A-Za-z0-9])?\\.)+"
                    + "[A-Za-z]{2,}$"
    );

    private static final Map<EditText, FieldAttachment> ATTACHMENTS = new WeakHashMap<>();

    private EmailValidator() {}

    /**
     * Returns true when the trimmed email is non-empty and matches standard email format.
     */
    public static boolean isValid(String email) {
        if (email == null) {
            return false;
        }
        String trimmed = email.trim();
        if (trimmed.isEmpty()) {
            return false;
        }
        return EMAIL_PATTERN.matcher(trimmed).matches();
    }

    /**
     * Returns an error message for empty or malformed email input, or null when valid.
     */
    public static String getError(String email) {
        if (email == null || email.trim().isEmpty()) {
            return ERROR_REQUIRED;
        }
        if (!isValid(email)) {
            return ERROR_INVALID;
        }
        return null;
    }

    /**
     * Attaches debounced (500ms), immediate-clear, and focus-loss email validation to an EditText.
     */
    public static void attach(EditText emailField) {
        if (emailField == null) {
            return;
        }

        FieldAttachment existing = ATTACHMENTS.remove(emailField);
        if (existing != null) {
            existing.detach();
        }

        FieldAttachment attachment = new FieldAttachment(emailField);
        ATTACHMENTS.put(emailField, attachment);
        attachment.bind();
    }

    /**
     * Cancels any pending debounced check, validates immediately, updates field error, and focuses if invalid.
     */
    public static boolean validate(EditText emailField) {
        if (emailField == null) {
            return false;
        }

        FieldAttachment attachment = ATTACHMENTS.get(emailField);
        if (attachment != null) {
            attachment.cancelPending();
        }

        String text = emailField.getText() != null ? emailField.getText().toString() : "";
        String error = getError(text);
        emailField.setError(error);

        if (error != null) {
            emailField.requestFocus();
            return false;
        }
        return true;
    }

    private static final class FieldAttachment {
        private final EditText emailField;
        private final Handler handler = new Handler(Looper.getMainLooper());
        private final Runnable validateRunnable;
        private final TextWatcher textWatcher;
        private final View.OnFocusChangeListener focusChangeListener;
        private final View.OnAttachStateChangeListener attachStateChangeListener;

        FieldAttachment(EditText emailField) {
            this.emailField = emailField;
            this.validateRunnable = () -> {
                String current = emailField.getText() != null ? emailField.getText().toString() : "";
                emailField.setError(getError(current));
            };

            this.textWatcher = new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {}

                @Override
                public void afterTextChanged(Editable s) {
                    cancelPending();
                    String text = s != null ? s.toString() : "";
                    if (isValid(text)) {
                        emailField.setError(null);
                    } else {
                        handler.postDelayed(validateRunnable, DEBOUNCE_DELAY_MS);
                    }
                }
            };

            this.focusChangeListener = (v, hasFocus) -> {
                if (!hasFocus) {
                    cancelPending();
                    String current = emailField.getText() != null ? emailField.getText().toString() : "";
                    emailField.setError(getError(current));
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
            emailField.addTextChangedListener(textWatcher);
            emailField.setOnFocusChangeListener(focusChangeListener);
            emailField.addOnAttachStateChangeListener(attachStateChangeListener);
        }

        void detach() {
            cancelPending();
            emailField.removeTextChangedListener(textWatcher);
            emailField.setOnFocusChangeListener(null);
            emailField.removeOnAttachStateChangeListener(attachStateChangeListener);
        }

        void cancelPending() {
            handler.removeCallbacks(validateRunnable);
        }
    }
}
