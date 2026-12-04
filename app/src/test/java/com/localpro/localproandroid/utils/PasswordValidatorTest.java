package com.localpro.localproandroid.utils;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class PasswordValidatorTest {

    @Test
    public void isValid_returnsTrue_forValidPasswords() {
        assertTrue(PasswordValidator.isValid("Abcdef1!"));
        assertTrue(PasswordValidator.isValid("MyP@ssw0rd"));
    }

    @Test
    public void isValid_returnsFalse_forInvalidPasswords() {
        assertFalse(PasswordValidator.isValid("abcdefg1!"));  // no uppercase
        assertFalse(PasswordValidator.isValid("ABCDEFG1!"));  // no lowercase
        assertFalse(PasswordValidator.isValid("Abcdefgh!"));  // no number
        assertFalse(PasswordValidator.isValid("Abcdefg11"));  // no special character
        assertFalse(PasswordValidator.isValid("Ab1!"));       // too short
        assertFalse(PasswordValidator.isValid(""));           // empty text
        assertFalse(PasswordValidator.isValid(null));
    }

    @Test
    public void getError_returnsNull_forValidPasswords() {
        assertNull(PasswordValidator.getError("Abcdef1!"));
        assertNull(PasswordValidator.getError("MyP@ssw0rd"));
    }

    @Test
    public void getError_returnsRequiredOrWeakMessage_forInvalidPasswords() {
        assertEquals(PasswordValidator.ERROR_REQUIRED, PasswordValidator.getError(""));
        assertEquals(PasswordValidator.ERROR_REQUIRED, PasswordValidator.getError(null));
        assertEquals(PasswordValidator.ERROR_WEAK, PasswordValidator.getError("abcdefg1!"));
        assertEquals(PasswordValidator.ERROR_WEAK, PasswordValidator.getError("ABCDEFG1!"));
        assertEquals(PasswordValidator.ERROR_WEAK, PasswordValidator.getError("Abcdefgh!"));
        assertEquals(PasswordValidator.ERROR_WEAK, PasswordValidator.getError("Abcdefg11"));
        assertEquals(PasswordValidator.ERROR_WEAK, PasswordValidator.getError("Ab1!"));
    }

    @Test
    public void evaluate_tracksEachRuleAccurately() {
        PasswordValidator.RuleStatus noUpper = PasswordValidator.evaluate("abcdefg1!");
        assertTrue(noUpper.minLength);
        assertFalse(noUpper.uppercase);
        assertTrue(noUpper.lowercase);
        assertTrue(noUpper.digit);
        assertTrue(noUpper.specialChar);
        assertFalse(noUpper.isAllValid());

        PasswordValidator.RuleStatus noLower = PasswordValidator.evaluate("ABCDEFG1!");
        assertTrue(noLower.minLength);
        assertTrue(noLower.uppercase);
        assertFalse(noLower.lowercase);
        assertTrue(noLower.digit);
        assertTrue(noLower.specialChar);
        assertFalse(noLower.isAllValid());

        PasswordValidator.RuleStatus noDigit = PasswordValidator.evaluate("Abcdefgh!");
        assertTrue(noDigit.minLength);
        assertTrue(noDigit.uppercase);
        assertTrue(noDigit.lowercase);
        assertFalse(noDigit.digit);
        assertTrue(noDigit.specialChar);
        assertFalse(noDigit.isAllValid());

        PasswordValidator.RuleStatus noSpecial = PasswordValidator.evaluate("Abcdefg11");
        assertTrue(noSpecial.minLength);
        assertTrue(noSpecial.uppercase);
        assertTrue(noSpecial.lowercase);
        assertTrue(noSpecial.digit);
        assertFalse(noSpecial.specialChar);
        assertFalse(noSpecial.isAllValid());

        PasswordValidator.RuleStatus tooShort = PasswordValidator.evaluate("Ab1!");
        assertFalse(tooShort.minLength);
        assertTrue(tooShort.uppercase);
        assertTrue(tooShort.lowercase);
        assertTrue(tooShort.digit);
        assertTrue(tooShort.specialChar);
        assertFalse(tooShort.isAllValid());
    }
}
