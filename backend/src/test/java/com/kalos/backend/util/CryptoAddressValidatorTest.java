package com.kalos.backend.util;

import com.kalos.backend.enums.CryptoNetworkCode;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CryptoAddressValidatorTest {

    private static final String VALID_TRON = "TR7NHqjeKQxGTCi8q8ZY4pL8otSzgjLj6t";      // contrat USDT TRC20
    private static final String VALID_BSC = "0x55d398326f99059fF775485246999027B3197955"; // contrat USDT BEP20

    @Test
    void accepts_valid_tron_address() {
        assertThat(CryptoAddressValidator.isValid(CryptoNetworkCode.USDT_TRC20, VALID_TRON)).isTrue();
    }

    @Test
    void rejects_tron_address_with_corrupted_checksum() {
        String corrupted = VALID_TRON.substring(0, 33) + (VALID_TRON.charAt(33) == 'a' ? 'b' : 'a');
        assertThat(CryptoAddressValidator.isValid(CryptoNetworkCode.USDT_TRC20, corrupted)).isFalse();
    }

    @Test
    void rejects_address_of_the_wrong_network() {
        assertThat(CryptoAddressValidator.isValid(CryptoNetworkCode.USDT_TRC20, VALID_BSC)).isFalse();
        assertThat(CryptoAddressValidator.isValid(CryptoNetworkCode.USDT_BEP20, VALID_TRON)).isFalse();
    }

    @Test
    void accepts_valid_bep20_address() {
        assertThat(CryptoAddressValidator.isValid(CryptoNetworkCode.USDT_BEP20, VALID_BSC)).isTrue();
    }

    @Test
    void rejects_malformed_or_null_values() {
        assertThat(CryptoAddressValidator.isValid(CryptoNetworkCode.USDT_BEP20, "0x1234")).isFalse();
        assertThat(CryptoAddressValidator.isValid(CryptoNetworkCode.USDT_BEP20, "0x" + "0".repeat(40))).isFalse();
        assertThat(CryptoAddressValidator.isValid(CryptoNetworkCode.USDT_TRC20, " " + VALID_TRON)).isFalse();
        assertThat(CryptoAddressValidator.isValid(CryptoNetworkCode.USDT_TRC20, null)).isFalse();
        assertThat(CryptoAddressValidator.isValid(null, VALID_TRON)).isFalse();
        assertThat(CryptoAddressValidator.isValid(CryptoNetworkCode.USDT_TRC20, "T0OIl" + "x".repeat(29))).isFalse();
    }
}