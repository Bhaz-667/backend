package com.kalos.backend.util;

import org.junit.jupiter.api.Test;

import java.util.Base64;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AesGcmSecretCipherTest {

    private final AesGcmSecretCipher cipher = new AesGcmSecretCipher(key());

    private static byte[] key() {
        byte[] k = new byte[32];
        new Random(1).nextBytes(k);
        return k;
    }

    @Test
    void roundtrip_hides_plaintext_and_uses_random_iv() {
        String encrypted = cipher.encrypt("JBSWY3DPEHPK3PXP", "admin-1");
        assertThat(encrypted).doesNotContain("JBSWY3DPEHPK3PXP");
        assertThat(cipher.decrypt(encrypted, "admin-1")).isEqualTo("JBSWY3DPEHPK3PXP");
        assertThat(cipher.encrypt("JBSWY3DPEHPK3PXP", "admin-1")).isNotEqualTo(encrypted);
    }

    @Test
    void secret_is_bound_to_its_owner() {
        String encrypted = cipher.encrypt("SECRET", "admin-1");
        assertThatThrownBy(() -> cipher.decrypt(encrypted, "admin-2")).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void tampering_is_detected() {
        byte[] raw = Base64.getDecoder().decode(cipher.encrypt("SECRET", "admin-1"));
        raw[raw.length - 1] ^= 1;
        String tampered = Base64.getEncoder().encodeToString(raw);
        assertThatThrownBy(() -> cipher.decrypt(tampered, "admin-1")).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void rejects_keys_that_are_not_32_bytes() {
        assertThatThrownBy(() -> new AesGcmSecretCipher(new byte[16])).isInstanceOf(IllegalArgumentException.class);
    }
}