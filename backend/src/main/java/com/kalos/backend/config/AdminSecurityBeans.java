package com.kalos.backend.config;

import com.kalos.backend.util.AesGcmSecretCipher;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
@RequiredArgsConstructor
public class AdminSecurityBeans {

    private static final int BCRYPT_COST = 12;

    private final AdminSecurityProperties properties;

    @Bean
    public PasswordEncoder adminPasswordEncoder() {
        return new BCryptPasswordEncoder(BCRYPT_COST);
    }

    @Bean
    public AesGcmSecretCipher totpSecretCipher() {
        return new AesGcmSecretCipher(properties.totpEncryptionKeyBytes());
    }
}