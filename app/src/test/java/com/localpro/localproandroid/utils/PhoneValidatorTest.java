package com.localpro.localproandroid.utils;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class PhoneValidatorTest {

    @Test
    public void isValid_returnsTrue_forValidSriLankanNumbers() {
        assertTrue(PhoneValidator.isValid("771234567"));
        assertTrue(PhoneValidator.isValid("0771234567"));
        assertTrue(PhoneValidator.isValid("+94771234567"));
        assertTrue(PhoneValidator.isValid("077-123-4567"));
        assertTrue(PhoneValidator.isValid("077 123 4567"));
        assertTrue(PhoneValidator.isValid("+94 077 123 4567"));
        assertTrue(PhoneValidator.isValid("701234567"));
        assertTrue(PhoneValidator.isValid("711234567"));
        assertTrue(PhoneValidator.isValid("721234567"));
        assertTrue(PhoneValidator.isValid("741234567"));
        assertTrue(PhoneValidator.isValid("751234567"));
        assertTrue(PhoneValidator.isValid("761234567"));
        assertTrue(PhoneValidator.isValid("781234567"));
    }

    @Test
    public void isValid_returnsFalse_forInvalidNumbers() {
        assertFalse(PhoneValidator.isValid(""));
        assertFalse(PhoneValidator.isValid("   "));
        assertFalse(PhoneValidator.isValid(null));
        assertFalse(PhoneValidator.isValid("731234567"));
        assertFalse(PhoneValidator.isValid("791234567"));
        assertFalse(PhoneValidator.isValid("77123456"));
        assertFalse(PhoneValidator.isValid("abc"));
    }

    @Test
    public void normalizeDigits_cutsOverlongInputToNineLocalDigits() {
        assertEquals("771234567", PhoneValidator.normalizeDigits("077123456789"));
        assertEquals("77 123 4567", PhoneValidator.formatLocal("077123456789"));
        assertEquals("+94771234567", PhoneValidator.toE164("077123456789"));
    }

    @Test
    public void toE164_formatsAllValidCasesWithoutSpaces() {
        assertEquals("+94771234567", PhoneValidator.toE164("771234567"));
        assertEquals("+94771234567", PhoneValidator.toE164("77 123 4567"));
        assertEquals("+94771234567", PhoneValidator.toE164("0771234567"));
        assertEquals("+94771234567", PhoneValidator.toE164("+94771234567"));
        assertEquals("+94771234567", PhoneValidator.toE164("077-123-4567"));
        assertEquals("+94771234567", PhoneValidator.toE164("077 123 4567"));
        assertEquals("+94771234567", PhoneValidator.toE164("+94 077 123 4567"));
        assertEquals("+94701234567", PhoneValidator.toE164("701234567"));
        assertEquals("+94781234567", PhoneValidator.toE164("781234567"));
    }

    @Test
    public void toE164_returnsNull_forInvalidNumbers() {
        assertNull(PhoneValidator.toE164(""));
        assertNull(PhoneValidator.toE164("731234567"));
        assertNull(PhoneValidator.toE164("791234567"));
        assertNull(PhoneValidator.toE164("77123456"));
        assertNull(PhoneValidator.toE164("abc"));
    }

    @Test
    public void getError_returnsExpectedMessages() {
        assertNull(PhoneValidator.getError("771234567"));
        assertNull(PhoneValidator.getError("+94 077 123 4567"));
        assertEquals(PhoneValidator.ERROR_REQUIRED, PhoneValidator.getError(""));
        assertEquals(PhoneValidator.ERROR_REQUIRED, PhoneValidator.getError("abc"));
        assertEquals(PhoneValidator.ERROR_INVALID_PREFIX, PhoneValidator.getError("731234567"));
        assertEquals(PhoneValidator.ERROR_INVALID_PREFIX, PhoneValidator.getError("791234567"));
        assertEquals(PhoneValidator.ERROR_INVALID_LENGTH, PhoneValidator.getError("77123456"));
    }

    @Test
    public void formatLocal_groupsDigitsWithSpaces() {
        assertEquals("", PhoneValidator.formatLocal("0"));
        assertEquals("7", PhoneValidator.formatLocal("7"));
        assertEquals("77", PhoneValidator.formatLocal("77"));
        assertEquals("77 1", PhoneValidator.formatLocal("771"));
        assertEquals("77 123", PhoneValidator.formatLocal("77123"));
        assertEquals("77 123 4", PhoneValidator.formatLocal("771234"));
        assertEquals("77 123 45", PhoneValidator.formatLocal("7712345"));
        assertEquals("77 123 4567", PhoneValidator.formatLocal("771234567"));
        assertEquals("77", PhoneValidator.formatLocal("077"));
        assertEquals("77 123 4567", PhoneValidator.formatLocal("+94 077-123-4567"));
    }
}
