package com.localpro.localproandroid.utils;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class EmailValidatorTest {

    @Test
    public void isValid_returnsTrue_forValidEmails() {
        assertTrue(EmailValidator.isValid("name@example.com"));
        assertTrue(EmailValidator.isValid("first.last@mail.co.lk"));
        assertTrue(EmailValidator.isValid("user+tag@gmail.com"));
        assertTrue(EmailValidator.isValid("  name@example.com  "));
    }

    @Test
    public void isValid_returnsFalse_forInvalidEmails() {
        assertFalse(EmailValidator.isValid(""));
        assertFalse(EmailValidator.isValid("   "));
        assertFalse(EmailValidator.isValid(null));
        assertFalse(EmailValidator.isValid("name"));
        assertFalse(EmailValidator.isValid("name@"));
        assertFalse(EmailValidator.isValid("@example.com"));
        assertFalse(EmailValidator.isValid("name@example"));
        assertFalse(EmailValidator.isValid("name@@example.com"));
        assertFalse(EmailValidator.isValid("name @example.com"));
    }

    @Test
    public void getError_returnsNull_forValidEmails() {
        assertNull(EmailValidator.getError("name@example.com"));
        assertNull(EmailValidator.getError("first.last@mail.co.lk"));
        assertNull(EmailValidator.getError("user+tag@gmail.com"));
    }

    @Test
    public void getError_returnsRequiredMessage_forEmptyOrNullEmail() {
        assertEquals(EmailValidator.ERROR_REQUIRED, EmailValidator.getError(""));
        assertEquals(EmailValidator.ERROR_REQUIRED, EmailValidator.getError("   "));
        assertEquals(EmailValidator.ERROR_REQUIRED, EmailValidator.getError(null));
    }

    @Test
    public void getError_returnsInvalidMessage_forMalformedEmails() {
        assertEquals(EmailValidator.ERROR_INVALID, EmailValidator.getError("name"));
        assertEquals(EmailValidator.ERROR_INVALID, EmailValidator.getError("name@"));
        assertEquals(EmailValidator.ERROR_INVALID, EmailValidator.getError("@example.com"));
        assertEquals(EmailValidator.ERROR_INVALID, EmailValidator.getError("name@example"));
        assertEquals(EmailValidator.ERROR_INVALID, EmailValidator.getError("name@@example.com"));
        assertEquals(EmailValidator.ERROR_INVALID, EmailValidator.getError("name @example.com"));
    }
}
