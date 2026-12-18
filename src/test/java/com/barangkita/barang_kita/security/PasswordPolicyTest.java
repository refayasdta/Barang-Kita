package com.barangkita.barang_kita.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PasswordPolicyTest {

    @Test
    void acceptsStrongPassword() {
        PasswordPolicy.ValidationResult result = PasswordPolicy.validate("BarangKita1!");
        assertTrue(result.isValid());
        assertTrue(result.violations().isEmpty());
        assertEquals("", result.getMessage());
    }

    @Test
    void rejectsNullOrEmptyPassword() {
        assertFalse(PasswordPolicy.validate(null).isValid());
        assertFalse(PasswordPolicy.validate("").isValid());
    }

    @Test
    void rejectsShortPassword() {
        PasswordPolicy.ValidationResult result = PasswordPolicy.validate("Ab1!xyz");
        assertFalse(result.isValid());
        assertTrue(result.getMessage().contains("minimal 8 karakter"));
    }

    @Test
    void rejectsPasswordExceedingMaxBytes() {
        String tooLong = "Aa1!" + "x".repeat(70);
        PasswordPolicy.ValidationResult result = PasswordPolicy.validate(tooLong);
        assertFalse(result.isValid());
        assertTrue(result.getMessage().contains("maksimal 72 karakter"));
    }

    @Test
    void rejectsMissingCharacterCategories() {
        assertFalse(PasswordPolicy.validate("password1!").isValid()); // missing uppercase
        assertFalse(PasswordPolicy.validate("PASSWORD1!").isValid()); // missing lowercase
        assertFalse(PasswordPolicy.validate("Password!!").isValid()); // missing digit
        assertFalse(PasswordPolicy.validate("Password12").isValid()); // missing special char
    }

    @Test
    void rejectsPasswordContainingWhitespace() {
        PasswordPolicy.ValidationResult result = PasswordPolicy.validate("Pass word1!");
        assertFalse(result.isValid());
        assertTrue(result.getMessage().contains("tidak boleh mengandung spasi"));
    }
}
