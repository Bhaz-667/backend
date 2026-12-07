package com.kalos.backend.util;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PhoneMaskerTest {

    @Test
    void masks_togolese_numbers_whatever_their_input_format() {
        assertThat(PhoneMasker.mask("+22890123456")).isEqualTo("+228 90 ** ** 56");
        assertThat(PhoneMasker.mask("22890123456")).isEqualTo("+228 90 ** ** 56");
        assertThat(PhoneMasker.mask("+228 90 12 34 56")).isEqualTo("+228 90 ** ** 56");
        assertThat(PhoneMasker.mask("+22890123456")).doesNotContain("1234");
    }

    @Test
    void masks_other_formats_without_leaking_the_middle_digits() {
        String masked = PhoneMasker.mask("+2250102030478");
        assertThat(masked).startsWith("+225").endsWith("78").doesNotContain("0102");
        assertThat(PhoneMasker.mask("12345")).isEqualTo("****");
    }

    @Test
    void returns_null_for_missing_numbers() {
        assertThat(PhoneMasker.mask(null)).isNull();
        assertThat(PhoneMasker.mask("  ")).isNull();
    }
}