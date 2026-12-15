package com.localpro.localproandroid.utils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Pure-Java validation rules and reference lists for provider onboarding steps.
 */
public final class OnboardingValidator {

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
}
