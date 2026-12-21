package com.localpro.localproandroid.utils;

import com.localpro.localproandroid.models.ServiceCitySelection;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class OnboardingValidatorTest {

    @Test
    public void experienceValidation_checksZeroToFiftyRange() {
        assertNull(OnboardingValidator.getExperienceError("0"));
        assertNull(OnboardingValidator.getExperienceError("5"));
        assertNull(OnboardingValidator.getExperienceError("50"));

        assertNotNull(OnboardingValidator.getExperienceError(""));
        assertNotNull(OnboardingValidator.getExperienceError("-1"));
        assertNotNull(OnboardingValidator.getExperienceError("51"));
        assertNotNull(OnboardingValidator.getExperienceError("abc"));
    }

    @Test
    public void hourlyRateValidation_requiresAtLeast300() {
        assertNull(OnboardingValidator.getHourlyRateError("300"));
        assertNull(OnboardingValidator.getHourlyRateError("500"));
        assertNull(OnboardingValidator.getHourlyRateError("1500"));

        assertNotNull(OnboardingValidator.getHourlyRateError(""));
        assertNotNull(OnboardingValidator.getHourlyRateError("299"));
        assertNotNull(OnboardingValidator.getHourlyRateError("0"));
        assertNotNull(OnboardingValidator.getHourlyRateError("-50"));
        assertNotNull(OnboardingValidator.getHourlyRateError("abc"));
    }

    @Test
    public void bioValidation_requires30To500Characters() {
        String thirtyChars = "123456789012345678901234567890";
        StringBuilder fiveHundred = new StringBuilder();
        for (int i = 0; i < 500; i++) fiveHundred.append('a');

        assertNull(OnboardingValidator.getBioError(thirtyChars));
        assertNull(OnboardingValidator.getBioError(fiveHundred.toString()));

        assertNotNull(OnboardingValidator.getBioError(""));
        assertNotNull(OnboardingValidator.getBioError("Short bio text under thirty"));
        assertNotNull(OnboardingValidator.getBioError(fiveHundred + "a"));
    }

    @Test
    public void districtsList_containsAll25SriLankanDistricts() {
        assertEquals(25, OnboardingValidator.SRI_LANKAN_DISTRICTS.size());
        assertTrue(OnboardingValidator.SRI_LANKAN_DISTRICTS.contains("Colombo"));
        assertTrue(OnboardingValidator.SRI_LANKAN_DISTRICTS.contains("Kandy"));
        assertTrue(OnboardingValidator.SRI_LANKAN_DISTRICTS.contains("Jaffna"));
        assertTrue(OnboardingValidator.SRI_LANKAN_DISTRICTS.contains("Nuwara Eliya"));
        assertTrue(OnboardingValidator.SRI_LANKAN_DISTRICTS.contains("Mullaitivu"));
    }

    @Test
    public void formatCategoriesForDisplay_handlesLegacyAndMultiSelect() {
        assertEquals("Plumbing", OnboardingValidator.formatCategoriesForDisplay(
                Collections.emptyList(), "plumbing", ""));
        assertEquals("Plumbing, Roof Repair", OnboardingValidator.formatCategoriesForDisplay(
                Arrays.asList("plumbing", "other"), "plumbing", "Roof Repair"));
        assertEquals("", OnboardingValidator.formatCategoriesForDisplay(
                Collections.emptyList(), "none", ""));
    }

    @Test
    public void documentValidation_acceptsOnlyJpgOrPngWithin5Mb() {
        assertTrue(OnboardingValidator.isSupportedDocumentMimeType("image/jpeg"));
        assertTrue(OnboardingValidator.isSupportedDocumentMimeType("image/jpg"));
        assertTrue(OnboardingValidator.isSupportedDocumentMimeType("image/png"));
        assertTrue(OnboardingValidator.isSupportedDocumentMimeType(" IMAGE/PNG "));
        assertFalse(OnboardingValidator.isSupportedDocumentMimeType("application/pdf"));
        assertFalse(OnboardingValidator.isSupportedDocumentMimeType("image/webp"));
        assertFalse(OnboardingValidator.isSupportedDocumentMimeType(null));

        assertTrue(OnboardingValidator.isSupportedDocumentExtension("nic_front.jpg"));
        assertTrue(OnboardingValidator.isSupportedDocumentExtension("nic_back.JPEG"));
        assertTrue(OnboardingValidator.isSupportedDocumentExtension("cert.png"));
        assertFalse(OnboardingValidator.isSupportedDocumentExtension("doc.pdf"));
        assertFalse(OnboardingValidator.isSupportedDocumentExtension("photo.webp"));
        assertFalse(OnboardingValidator.isSupportedDocumentExtension(null));

        assertTrue(OnboardingValidator.isWithinMaxFileSize(1024));
        assertTrue(OnboardingValidator.isWithinMaxFileSize(OnboardingValidator.MAX_DOCUMENT_BYTES));
        assertFalse(OnboardingValidator.isWithinMaxFileSize(0));
        assertFalse(OnboardingValidator.isWithinMaxFileSize(-1));
        assertFalse(OnboardingValidator.isWithinMaxFileSize(OnboardingValidator.MAX_DOCUMENT_BYTES + 1));
    }

    @Test
    public void experienceStepper_clampsBetween0And50() {
        assertEquals(0, OnboardingValidator.stepExperience("", -1));
        assertEquals(1, OnboardingValidator.stepExperience("", 1));
        assertEquals(0, OnboardingValidator.stepExperience("0", -1));
        assertEquals(6, OnboardingValidator.stepExperience("5", 1));
        assertEquals(4, OnboardingValidator.stepExperience("5", -1));
        assertEquals(50, OnboardingValidator.stepExperience("50", 1));
        assertEquals(50, OnboardingValidator.parseExperienceValue("99"));
        assertEquals(0, OnboardingValidator.parseExperienceValue("abc"));
    }

    @Test
    public void filterDigitsOnly_stripsNonDigits() {
        assertEquals("150050", OnboardingValidator.filterDigitsOnly("Rs. 1,500.50abc"));
        assertEquals("1500", OnboardingValidator.filterDigitsOnly("Rs. 1,500/-"));
        assertEquals("25", OnboardingValidator.filterDigitsOnly(" 2a5- "));
        assertEquals("", OnboardingValidator.filterDigitsOnly("abc"));
        assertEquals("", OnboardingValidator.filterDigitsOnly(null));
    }

    @Test
    public void locationHelper_handlesWholeDistrictAndCitySync() {
        List<String> districts = Arrays.asList("Nuwara Eliya", "Colombo");
        List<String> keys = Arrays.asList(
                SriLankaLocationHelper.encodeWholeDistrictValue("Nuwara Eliya"),
                SriLankaLocationHelper.encodeCityValue("Colombo", "Maharagama"),
                SriLankaLocationHelper.encodeCityValue("Colombo", "Dehiwala")
        );

        List<ServiceCitySelection> parsed = SriLankaLocationHelper.fromOptionValues(districts, keys);
        assertEquals(2, parsed.size());
        assertTrue(parsed.get(0).isWholeDistrict());
        assertEquals(0, parsed.get(0).getCities().size());
        assertFalse(parsed.get(1).isWholeDistrict());
        assertEquals(Arrays.asList("Maharagama", "Dehiwala"), parsed.get(1).getCities());
        assertTrue(SriLankaLocationHelper.hasCompleteCoverage(districts, parsed));

        // Missing coverage for Colombo when removed
        List<ServiceCitySelection> onlyNuwaraEliya = SriLankaLocationHelper.syncWithDistricts(
                Collections.singletonList("Nuwara Eliya"), parsed);
        assertEquals(1, onlyNuwaraEliya.size());
        assertFalse(SriLankaLocationHelper.hasCompleteCoverage(districts, onlyNuwaraEliya));
    }
}
