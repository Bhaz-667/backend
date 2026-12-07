package com.kalos.backend.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PasswordPolicyTest {

    private static final String EMAIL = "azim.admin@kalos.io";

    @Test
    void accepts_a_strong_password() {
        assertThat(PasswordPolicy.violation("Tr0ub4dor-horse-9", EMAIL)).isEmpty();
    }

    @Test
    void rejects_short_null_or_single_class_passwords() {
        assertThat(PasswordPolicy.violation("Ab1defgh", EMAIL)).isPresent();
        assertThat(PasswordPolicy.violation(null, EMAIL)).isPresent();
        assertThat(PasswordPolicy.violation("abcdefghijklmnop", EMAIL)).isPresent();
        assertThat(PasswordPolicy.violation("123456789012345", EMAIL)).isPresent();
        assertThat(PasswordPolicy.violation("aaaaaaaaaaaa1", EMAIL)).isPresent();
    }

    @Test
    void rejects_passwords_containing_the_email_identifier() {
        assertThat(PasswordPolicy.violation("xxAzim.AdminYY99", EMAIL)).isPresent();
        assertThat(PasswordPolicy.violation("Abc-9-Qwerty-Zx", "ab@x.io")).isEmpty();
    }

    @Test
    void enforces_the_bcrypt_72_byte_limit() {
        String max = "aB3dE5gH7jK9".repeat(6);
        assertThat(PasswordPolicy.violation(max, EMAIL)).isEmpty();
        assertThat(PasswordPolicy.violation(max + "x", EMAIL)).isPresent();
        assertThat(PasswordPolicy.violation("é".repeat(37) + "a1bcd", EMAIL)).isPresent();
    }
}