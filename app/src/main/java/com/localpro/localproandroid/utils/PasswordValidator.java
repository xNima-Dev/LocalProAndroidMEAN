package com.localpro.localproandroid.utils;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;

import com.google.android.material.textfield.TextInputLayout;

/**
 * Shared password validation utility and live EditText checklist/error binder.
 */
public final class PasswordValidator {

    public static final int MIN_LENGTH = 8;
    public static final String ERROR_REQUIRED = "Password is required";
    public static final String ERROR_WEAK = "Password does not meet all requirements";

    private PasswordValidator() {}

    /**
     * Snapshot of all five password rules for a given input.
     */
    public static final class RuleStatus {
        public final boolean minLength;
        public final boolean uppercase;
        public final boolean lowercase;
        public final boolean digit;
        public final boolean specialChar;

        public RuleStatus(boolean minLength, boolean uppercase, boolean lowercase,
                          boolean digit, boolean specialChar) {
            this.minLength = minLength;
            this.uppercase = uppercase;
            this.lowercase = lowercase;
            this.digit = digit;
            this.specialChar = specialChar;
        }

        public boolean isAllValid() {
            return minLength && uppercase && lowercase && digit && specialChar;
        }
    }

    /**
     * Callback invoked whenever password rule statuses change.
     */
    public interface StatusListener {
        void onStatusChanged(RuleStatus status);
    }

    public static boolean hasMinLength(String password) {
        return password != null && password.length() >= MIN_LENGTH;
    }

    public static boolean hasUppercase(String password) {
        if (password == null) {
            return false;
        }
        for (int i = 0; i < password.length(); i++) {
            if (Character.isUpperCase(password.charAt(i))) {
                return true;
            }
        }
        return false;
    }

    public static boolean hasLowercase(String password) {
        if (password == null) {
            return false;
        }
        for (int i = 0; i < password.length(); i++) {
            if (Character.isLowerCase(password.charAt(i))) {
                return true;
            }
        }
        return false;
    }

    public static boolean hasDigit(String password) {
        if (password == null) {
            return false;
        }
        for (int i = 0; i < password.length(); i++) {
            if (Character.isDigit(password.charAt(i))) {
                return true;
            }
        }
        return false;
    }

    public static boolean hasSpecialChar(String password) {
        if (password == null) {
            return false;
        }
        for (int i = 0; i < password.length(); i++) {
            char ch = password.charAt(i);
            if (!Character.isLetterOrDigit(ch) && !Character.isWhitespace(ch)) {
                return true;
            }
        }
        return false;
    }

    public static RuleStatus evaluate(String password) {
        return new RuleStatus(
                hasMinLength(password),
                hasUppercase(password),
                hasLowercase(password),
                hasDigit(password),
                hasSpecialChar(password)
        );
    }

    public static boolean isValid(String password) {
        return evaluate(password).isAllValid();
    }

    public static String getError(String password) {
        if (password == null || password.trim().isEmpty()) {
            return ERROR_REQUIRED;
        }
        if (!isValid(password)) {
            return ERROR_WEAK;
        }
        return null;
    }

    /**
     * Attaches live typing and focus-loss validation to a password field and its TextInputLayout.
     */
    public static void attach(EditText passwordField,
                              TextInputLayout passwordLayout,
                              StatusListener listener) {
        attach(passwordField, passwordLayout, null, listener);
    }

    /**
     * Attaches live typing, tap/focus checklist visibility, and focus-loss validation.
     */
    public static void attach(EditText passwordField,
                              TextInputLayout passwordLayout,
                              View checklistContainer,
                              StatusListener listener) {
        if (passwordField == null) {
            return;
        }

        final boolean[] hasInteracted = {false};

        String initial = passwordField.getText() != null ? passwordField.getText().toString() : "";
        if (listener != null) {
            listener.onStatusChanged(evaluate(initial));
        }
        if (checklistContainer != null) {
            checklistContainer.setVisibility(View.GONE);
        }

        Runnable revealChecklistIfInvalid = () -> {
            hasInteracted[0] = true;
            if (checklistContainer != null) {
                String current = passwordField.getText() != null ? passwordField.getText().toString() : "";
                checklistContainer.setVisibility(isValid(current) ? View.GONE : View.VISIBLE);
            }
        };

        passwordField.setOnClickListener(v -> revealChecklistIfInvalid.run());

        passwordField.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                String text = s != null ? s.toString() : "";
                if (!text.isEmpty()) {
                    hasInteracted[0] = true;
                }

                RuleStatus status = evaluate(text);
                if (listener != null) {
                    listener.onStatusChanged(status);
                }
                if (status.isAllValid()) {
                    if (passwordLayout != null) {
                        passwordLayout.setError(null);
                        passwordLayout.setErrorEnabled(false);
                    }
                    if (checklistContainer != null) {
                        checklistContainer.setVisibility(View.GONE);
                    }
                } else if (checklistContainer != null && hasInteracted[0]) {
                    checklistContainer.setVisibility(View.VISIBLE);
                }
            }
        });

        passwordField.setOnFocusChangeListener((v, hasFocus) -> {
            if (hasFocus) {
                revealChecklistIfInvalid.run();
                return;
            }

            if (passwordLayout != null) {
                String current = passwordField.getText() != null ? passwordField.getText().toString() : "";
                String error = getError(current);
                if (error != null) {
                    passwordLayout.setErrorEnabled(true);
                    passwordLayout.setError(error);
                } else {
                    passwordLayout.setError(null);
                    passwordLayout.setErrorEnabled(false);
                }
            }

            // Keep checklist visible while invalid even after losing focus; hide when valid.
            if (checklistContainer != null) {
                String current = passwordField.getText() != null ? passwordField.getText().toString() : "";
                if (isValid(current)) {
                    checklistContainer.setVisibility(View.GONE);
                } else if (hasInteracted[0]) {
                    checklistContainer.setVisibility(View.VISIBLE);
                }
            }
        });
    }

    /**
     * Validates immediately, updates the TextInputLayout error border, and focuses if invalid.
     */
    public static boolean validate(EditText passwordField, TextInputLayout passwordLayout) {
        if (passwordField == null) {
            return false;
        }

        String text = passwordField.getText() != null ? passwordField.getText().toString() : "";
        String error = getError(text);
        if (passwordLayout != null) {
            if (error != null) {
                passwordLayout.setErrorEnabled(true);
                passwordLayout.setError(error);
            } else {
                passwordLayout.setError(null);
                passwordLayout.setErrorEnabled(false);
            }
        } else {
            passwordField.setError(error);
        }

        if (error != null) {
            passwordField.requestFocus();
            return false;
        }
        return true;
    }
}
