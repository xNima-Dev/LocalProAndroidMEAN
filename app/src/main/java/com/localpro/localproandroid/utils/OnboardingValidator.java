package com.localpro.localproandroid.utils;

import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextWatcher;
import android.view.View;
import android.widget.EditText;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Pure-Java validation rules, input helpers, and live EditText validation binder for provider onboarding.
 */
public final class OnboardingValidator {

    public static final long DEBOUNCE_DELAY_MS = 500L;
    public static final int EXPERIENCE_MIN = 0;
    public static final int EXPERIENCE_MAX = 50;
    public static final double HOURLY_RATE_MIN = 300.0;
    public static final int BIO_MIN_LENGTH = 30;
    public static final int BIO_MAX_LENGTH = 500;
    public static final int OTHER_MIN_LENGTH = 2;
    public static final int OTHER_MAX_LENGTH = 50;
    public static final long MAX_DOCUMENT_BYTES = 5L * 1024L * 1024L;

    public static final List<String> SRI_LANKAN_DISTRICTS = Collections.unmodifiableList(Arrays.asList(
            "Ampara", "Anuradhapura", "Badulla", "Batticaloa", "Colombo",
            "Galle", "Gampaha", "Hambantota", "Jaffna", "Kalutara",
            "Kandy", "Kegalle", "Kilinochchi", "Kurunegala", "Mannar",
            "Matale", "Matara", "Monaragala", "Mullaitivu", "Nuwara Eliya",
            "Polonnaruwa", "Puttalam", "Ratnapura", "Trincomalee", "Vavuniya"
    ));

    private OnboardingValidator() {}

    public static String getExperienceError(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return "Experience is required";
        }
        String trimmed = raw.trim();
        if (!trimmed.matches("^\\d+$")) {
            return "Experience must be a whole number (0 to 50)";
        }
        try {
            int years = Integer.parseInt(trimmed);
            if (years < EXPERIENCE_MIN || years > EXPERIENCE_MAX) {
                return "Experience must be between 0 and 50 years";
            }
            return null;
        } catch (NumberFormatException e) {
            return "Experience must be between 0 and 50 years";
        }
    }

    public static String getHourlyRateError(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return "Hourly rate is required";
        }
        String trimmed = raw.trim();
        if (!trimmed.matches("^\\d+(\\.\\d+)?$")) {
            return "Hourly rate must be a valid number";
        }
        try {
            double rate = Double.parseDouble(trimmed);
            if (rate < HOURLY_RATE_MIN) {
                return "Hourly rate must be at least Rs. 300";
            }
            return null;
        } catch (NumberFormatException e) {
            return "Hourly rate must be a valid number";
        }
    }

    public static String getBioError(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return "Bio is required";
        }
        int len = raw.trim().length();
        if (len < BIO_MIN_LENGTH) {
            return "Bio must be at least " + BIO_MIN_LENGTH + " characters";
        }
        if (len > BIO_MAX_LENGTH) {
            return "Bio must be at most " + BIO_MAX_LENGTH + " characters";
        }
        return null;
    }

    public static String getOtherServiceError(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return "Please specify your service type";
        }
        int len = raw.trim().length();
        if (len < OTHER_MIN_LENGTH || len > OTHER_MAX_LENGTH) {
            return "Other service type must be 2 to 50 characters";
        }
        return null;
    }

    /**
     * Formats provider categories safely for either new list fields or legacy single-string fields.
     */
    public static String formatCategoriesForDisplay(List<String> serviceCategories,
                                                    String legacyCategory,
                                                    String otherServiceType) {
        List<String> items = new ArrayList<>();
        if (serviceCategories != null && !serviceCategories.isEmpty()) {
            for (String cat : serviceCategories) {
                if (cat == null) continue;
                String trimmed = cat.trim();
                if (trimmed.isEmpty() || "none".equalsIgnoreCase(trimmed)) continue;
                if ("other".equalsIgnoreCase(trimmed) && otherServiceType != null && !otherServiceType.trim().isEmpty()) {
                    items.add(otherServiceType.trim());
                } else {
                    items.add(formatCategorySlug(trimmed));
                }
            }
        }
        if (items.isEmpty() && legacyCategory != null) {
            String trimmed = legacyCategory.trim();
            if (!trimmed.isEmpty() && !"none".equalsIgnoreCase(trimmed)) {
                if ("other".equalsIgnoreCase(trimmed) && otherServiceType != null && !otherServiceType.trim().isEmpty()) {
                    items.add(otherServiceType.trim());
                } else {
                    items.add(formatCategorySlug(trimmed));
                }
            }
        }
        return String.join(", ", items);
    }

    private static String formatCategorySlug(String slug) {
        String[] parts = slug.replace("_", "-").split("-");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            sb.append(Character.toUpperCase(part.charAt(0)));
            if (part.length() > 1) {
                sb.append(part.substring(1).toLowerCase());
            }
        }
        return sb.toString();
    }

    public static boolean isSupportedDocumentMimeType(String mimeType) {
        if (mimeType == null) {
            return false;
        }
        String normalized = mimeType.trim().toLowerCase();
        return "image/jpeg".equals(normalized)
                || "image/jpg".equals(normalized)
                || "image/png".equals(normalized);
    }

    public static boolean isSupportedDocumentExtension(String fileName) {
        if (fileName == null) {
            return false;
        }
        String lower = fileName.trim().toLowerCase();
        return lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png");
    }

    public static boolean isWithinMaxFileSize(long sizeBytes) {
        return sizeBytes > 0 && sizeBytes <= MAX_DOCUMENT_BYTES;
    }

    /**
     * Parses experience text cleanly, defaulting to 0 for empty or malformed values.
     */
    public static int parseExperienceValue(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return EXPERIENCE_MIN;
        }
        try {
            int parsed = Integer.parseInt(raw.trim());
            return clampExperience(parsed);
        } catch (NumberFormatException e) {
            return EXPERIENCE_MIN;
        }
    }

    /**
     * Applies a stepper delta to experience years and clamps to [EXPERIENCE_MIN, EXPERIENCE_MAX].
     */
    public static int stepExperience(String currentRaw, int delta) {
        int current = (currentRaw == null || currentRaw.trim().isEmpty())
                ? EXPERIENCE_MIN
                : parseExperienceValue(currentRaw);
        return clampExperience(current + delta);
    }

    public static int clampExperience(int years) {
        return Math.max(EXPERIENCE_MIN, Math.min(EXPERIENCE_MAX, years));
    }

    /**
     * Strips any non-ASCII-digit characters (supports keyboard input and pasted text).
     */
    public static String filterDigitsOnly(CharSequence source) {
        if (source == null || source.length() == 0) {
            return "";
        }
        StringBuilder sb = new StringBuilder(source.length());
        for (int i = 0; i < source.length(); i++) {
            char c = source.charAt(i);
            if (c >= '0' && c <= '9') {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    /**
     * Returns an InputFilter that rejects non-digit characters while preserving valid pastes.
     */
    public static InputFilter createDigitsOnlyFilter() {
        return (source, start, end, dest, dstart, dend) -> {
            StringBuilder clean = null;
            for (int i = start; i < end; i++) {
                char c = source.charAt(i);
                if (c < '0' || c > '9') {
                    if (clean == null) {
                        clean = new StringBuilder(end - start);
                        clean.append(source, start, i);
                    }
                } else if (clean != null) {
                    clean.append(c);
                }
            }
            return clean;
        };
    }

    /**
     * Error evaluator for generic EditText live/blur validation, following EmailValidator's pattern.
     */
    public interface FieldErrorProvider {
        String getError(String value);
    }

    private static final Map<EditText, FieldAttachment> ATTACHMENTS = new WeakHashMap<>();

    /**
     * Attaches debounced (500ms), immediate-clear, and blur validation to an EditText.
     */
    public static void attachFieldValidation(EditText field, FieldErrorProvider errorProvider) {
        if (field == null || errorProvider == null) {
            return;
        }
        FieldAttachment existing = ATTACHMENTS.remove(field);
        if (existing != null) {
            existing.detach();
        }
        FieldAttachment attachment = new FieldAttachment(field, errorProvider);
        ATTACHMENTS.put(field, attachment);
        attachment.bind();
    }

    /**
     * Cancels pending debounce, validates immediately, sets error, and returns true if valid.
     */
    public static boolean validateField(EditText field, FieldErrorProvider errorProvider) {
        if (field == null || errorProvider == null) {
            return false;
        }
        FieldAttachment attachment = ATTACHMENTS.get(field);
        if (attachment != null) {
            attachment.cancelPending();
        }
        String text = field.getText() != null ? field.getText().toString() : "";
        String error = errorProvider.getError(text);
        field.setError(error);
        return error == null;
    }

    private static final class FieldAttachment {
        private final EditText field;
        private final FieldErrorProvider errorProvider;
        private final Handler handler = new Handler(Looper.getMainLooper());
        private final Runnable validateRunnable;
        private final TextWatcher textWatcher;
        private final View.OnFocusChangeListener focusChangeListener;
        private final View.OnAttachStateChangeListener attachStateChangeListener;

        FieldAttachment(EditText field, FieldErrorProvider errorProvider) {
            this.field = field;
            this.errorProvider = errorProvider;
            this.validateRunnable = () -> {
                if (field.getVisibility() != View.VISIBLE) {
                    field.setError(null);
                    return;
                }
                String current = field.getText() != null ? field.getText().toString() : "";
                field.setError(errorProvider.getError(current));
            };

            this.textWatcher = new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {}

                @Override
                public void afterTextChanged(Editable s) {
                    cancelPending();
                    if (field.getVisibility() != View.VISIBLE) {
                        field.setError(null);
                        return;
                    }
                    String text = s != null ? s.toString() : "";
                    if (errorProvider.getError(text) == null) {
                        field.setError(null);
                    } else {
                        handler.postDelayed(validateRunnable, DEBOUNCE_DELAY_MS);
                    }
                }
            };

            this.focusChangeListener = (v, hasFocus) -> {
                if (!hasFocus) {
                    cancelPending();
                    if (field.getVisibility() != View.VISIBLE) {
                        field.setError(null);
                        return;
                    }
                    String current = field.getText() != null ? field.getText().toString() : "";
                    field.setError(errorProvider.getError(current));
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
            field.addTextChangedListener(textWatcher);
            field.setOnFocusChangeListener(focusChangeListener);
            field.addOnAttachStateChangeListener(attachStateChangeListener);
        }

        void detach() {
            cancelPending();
            field.removeTextChangedListener(textWatcher);
            field.setOnFocusChangeListener(null);
            field.removeOnAttachStateChangeListener(attachStateChangeListener);
        }

        void cancelPending() {
            handler.removeCallbacks(validateRunnable);
        }
    }
}
