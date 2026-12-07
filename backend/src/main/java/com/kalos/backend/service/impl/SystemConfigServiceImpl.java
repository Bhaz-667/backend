package com.kalos.backend.service.impl;

import com.kalos.backend.entity.SystemConfig;
import com.kalos.backend.exception.SystemConfigNotFoundException;
import com.kalos.backend.repository.SystemConfigRepository;
import com.kalos.backend.service.SystemConfigEntry;
import com.kalos.backend.service.SystemConfigService;
import com.kalos.backend.util.SystemConfigKeys;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class SystemConfigServiceImpl implements SystemConfigService {

    private final SystemConfigRepository systemConfigRepository;

    @Override
    @Transactional(readOnly = true)
    public String getString(String key) {
        return findRawValue(key).orElseThrow(() -> new SystemConfigNotFoundException(key));
    }

    @Override
    @Transactional(readOnly = true)
    public String getString(String key, String defaultValue) {
        return findRawValue(key).orElse(defaultValue);
    }

    @Override
    public int getInt(String key) {
        return Integer.parseInt(getString(key).trim());
    }

    @Override
    public int getInt(String key, int defaultValue) {
        return findRawValue(key).map(v -> Integer.parseInt(v.trim())).orElse(defaultValue);
    }

    @Override
    public BigDecimal getDecimal(String key) {
        return new BigDecimal(getString(key).trim());
    }

    @Override
    public BigDecimal getDecimal(String key, BigDecimal defaultValue) {
        return findRawValue(key).map(v -> new BigDecimal(v.trim())).orElse(defaultValue);
    }

    @Override
    public boolean getBoolean(String key) {
        return Boolean.parseBoolean(getString(key).trim());
    }

    @Override
    public boolean getBoolean(String key, boolean defaultValue) {
        return findRawValue(key).map(v -> Boolean.parseBoolean(v.trim())).orElse(defaultValue);
    }

    @Override
    public BigDecimal getMinTransactionAmountFcfa() {
        return getDecimal(SystemConfigKeys.TRANSACTION_MIN_AMOUNT_FCFA);
    }

    @Override
    public BigDecimal getMaxTransactionAmountFcfa() {
        return getDecimal(SystemConfigKeys.TRANSACTION_MAX_AMOUNT_FCFA);
    }

    @Override
    public int getDepositTimeoutMinutes() {
        return getInt(SystemConfigKeys.DEPOSIT_TIMEOUT_MINUTES);
    }

    @Override
    public int getIdempotencyKeyTtlHours() {
        return getInt(SystemConfigKeys.IDEMPOTENCY_KEY_TTL_HOURS);
    }

    @Override
    public int getPaymentProcessingReconciliationThresholdMinutes() {
        return getInt(SystemConfigKeys.PAYMENT_PROCESSING_RECONCILIATION_THRESHOLD_MINUTES);
    }

    @Override
    public int getPaymentProcessingHardFailureThresholdMinutes() {
        return getInt(SystemConfigKeys.PAYMENT_PROCESSING_HARD_FAILURE_THRESHOLD_MINUTES);
    }

    @Override
    public BigDecimal getCommissionRatePercent() {
        return getDecimal(SystemConfigKeys.COMMISSION_RATE_PERCENT);
    }

    @Override
    public BigDecimal getDepositUnderpaymentToleranceUsdt() {
        return getDecimal(SystemConfigKeys.DEPOSIT_UNDERPAYMENT_TOLERANCE_USDT, new BigDecimal("0.01"));
    }

    @Override
    public int getMobileMoneyPaymentTimeoutMinutes() {
        return getInt(SystemConfigKeys.MM_PAYMENT_TIMEOUT_MINUTES, 15);
    }

    @Override
    public boolean isFlow2NetworkFeeDeducted() {
        return getBoolean(SystemConfigKeys.MM_TO_CRYPTO_DEDUCT_NETWORK_FEE, true);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SystemConfigEntry> findEntries(Collection<String> keys) {
        return systemConfigRepository.findByConfigKeyIn(keys).stream()
                .map(c -> new SystemConfigEntry(c.getConfigKey(), c.getConfigValue(), c.getUpdatedAt()))
                .toList();
    }

    @Override
    @Transactional
    public List<SystemConfigEntry> lockEntries(Collection<String> keys) {
        return systemConfigRepository.lockByConfigKeyIn(keys).stream()
                .map(c -> new SystemConfigEntry(c.getConfigKey(), c.getConfigValue(), c.getUpdatedAt()))
                .toList();
    }

    @Override
    @Transactional
    public SystemConfigEntry applyValue(String key, String newValue) {
        SystemConfig config = systemConfigRepository.findByConfigKey(key)
                .orElseThrow(() -> new IllegalStateException("Paramètre inexistant : " + key));
        config.setConfigValue(newValue);
        systemConfigRepository.saveAndFlush(config);
        return new SystemConfigEntry(config.getConfigKey(), config.getConfigValue(), config.getUpdatedAt());
    }

    private Optional<String> findRawValue(String key) {
        return systemConfigRepository.findByConfigKey(key).map(SystemConfig::getConfigValue);
    }
}