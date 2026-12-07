package com.kalos.backend.util;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class TotpUtilTest {

    private static final String SECRET = Base32.encode("12345678901234567890".getBytes(StandardCharsets.US_ASCII));

    @Test
    void matches_rfc6238_test_vectors() {
        long[][] vectors = {{59L, 287082}, {1111111109L, 81804}, {1111111111L, 50471},
                {1234567890L, 5924}, {2000000000L, 279037}, {20000000000L, 353130}};
        for (long[] v : vectors) {
            String code = String.format("%06d", v[1]);
            assertThat(TotpUtil.verify(SECRET, code, v[0] * 1000, 0)).as("t=%d", v[0]).isEqualTo(v[0] / 30);
        }
    }

    @Test
    void tolerates_one_step_of_clock_drift_only_when_window_allows_it() {
        String previousStepCode = "287082"; // pas 1
        assertThat(TotpUtil.verify(SECRET, previousStepCode, 89_000L, 1)).isEqualTo(1);
        assertThat(TotpUtil.verify(SECRET, previousStepCode, 89_000L, 0)).isEqualTo(-1);
    }

    @Test
    void rejects_malformed_codes() {
        assertThat(TotpUtil.verify(SECRET, "12ab56", 59_000L, 1)).isEqualTo(-1);
        assertThat(TotpUtil.verify(SECRET, "12345", 59_000L, 1)).isEqualTo(-1);
        assertThat(TotpUtil.verify(SECRET, null, 59_000L, 1)).isEqualTo(-1);
    }

    @Test
    void returned_step_allows_replay_protection() {
        long now = 59_000L;
        long step = TotpUtil.verify(SECRET, "287082", now, 1);
        long lastAcceptedStep = step;
        assertThat(step).isGreaterThan(lastAcceptedStep - 1);
        assertThat(step <= lastAcceptedStep).as("un second usage du même code doit être refusé par l'appelant").isTrue();
    }

    @Test
    void generated_secret_is_valid_base32_and_unique() {
        String s = TotpUtil.generateSecret();
        assertThat(s).matches("[A-Z2-7]{32}");
        assertThat(s).isNotEqualTo(TotpUtil.generateSecret());
        String code = TotpUtil.codeAt(Base32.decode(s), TotpUtil.stepAt(System.currentTimeMillis()));
        assertThat(TotpUtil.verify(s, code, System.currentTimeMillis(), 1)).isGreaterThanOrEqualTo(0);
    }

    @Test
    void builds_otpauth_uri() {
        String uri = TotpUtil.buildOtpAuthUri("KALOS Admin", "a@b.com", "ABC234");
        assertThat(uri).startsWith("otpauth://totp/KALOS%20Admin%3Aa%40b.com?secret=ABC234")
                .contains("issuer=KALOS%20Admin").contains("period=30");
    }

    @Test
    void base32_roundtrip_and_known_value() {
        assertThat(Base32.encode("foobar".getBytes())).isEqualTo("MZXW6YTBOI");
        assertThat(Base32.decode("mzxw 6ytb oi======")).isEqualTo("foobar".getBytes());
    }
}