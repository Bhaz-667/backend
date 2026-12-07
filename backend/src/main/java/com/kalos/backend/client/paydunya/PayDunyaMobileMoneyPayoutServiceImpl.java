package com.kalos.backend.client.paydunya;

import com.fasterxml.jackson.databind.JsonNode;
import com.kalos.backend.client.paydunya.dto.PayDunyaDisburseStatusResponse;
import com.kalos.backend.client.paydunya.dto.PayDunyaGetInvoiceRequest;
import com.kalos.backend.client.paydunya.dto.PayDunyaGetInvoiceResponse;
import com.kalos.backend.client.paydunya.dto.PayDunyaSubmitInvoiceRequest;
import com.kalos.backend.client.paydunya.dto.PayDunyaSubmitInvoiceResponse;
import com.kalos.backend.config.PayDunyaProperties;
import com.kalos.backend.enums.MobileMoneyOperator;
import com.kalos.backend.exception.ExternalProviderException;
import com.kalos.backend.service.MobileMoneyPayoutService;
import com.kalos.backend.service.MobileMoneyPayoutStatusService;
import com.kalos.backend.service.PayoutStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
@RequiredArgsConstructor
@Slf4j
public class PayDunyaMobileMoneyPayoutServiceImpl implements MobileMoneyPayoutService, MobileMoneyPayoutStatusService {

    private static final String SUCCESS_CODE = "00";
    private static final String TOGO_COUNTRY_CODE = "228";

    private final PayDunyaClient payDunyaClient;
    private final PayDunyaProperties properties;

    @Override
    public String createPayoutOrder(String transactionReference, long amountFcfa, String phoneNumber, MobileMoneyOperator operator) {
        PayDunyaGetInvoiceResponse response = payDunyaClient.getInvoice(new PayDunyaGetInvoiceRequest(
                toLocalNumber(phoneNumber),
                amountFcfa,
                PayDunyaOperatorMapper.toWithdrawMode(operator),
                properties.getCallbackUrl()
        ));

        if (response == null || !isSuccess(response.responseCode())
                || response.disburseToken() == null || response.disburseToken().isBlank()) {
            throw new ExternalProviderException("PayDunya", "Création de l'ordre refusée pour " + transactionReference
                    + " (code " + (response == null ? "?" : response.responseCode()) + " : "
                    + (response == null ? "?" : response.responseText()) + ")");
        }
        return response.disburseToken();
    }

    @Override
    public void submitPayoutOrder(String transactionReference, String payoutToken) {
        PayDunyaSubmitInvoiceResponse response = payDunyaClient.submitInvoice(
                new PayDunyaSubmitInvoiceRequest(payoutToken, transactionReference));

        if (response == null || !isSuccess(response.responseCode())) {
            throw new ExternalProviderException("PayDunya", "Soumission non confirmée pour " + transactionReference
                    + " (code " + (response == null ? "?" : response.responseCode()) + ")");
        }
    }

    @Override
    public PayoutStatus queryStatus(String transactionReference, String payoutToken) {
        try {
            PayDunyaDisburseStatusResponse response = payDunyaClient.checkStatus(payoutToken);
            if (response == null || response.status() == null) {
                return PayoutStatus.UNKNOWN;
            }
            if (response.disburseId() != null && !response.disburseId().equals(transactionReference)) {
                log.error("check-status incohérent : disburse_id={} pour la transaction {}", response.disburseId(), transactionReference);
                return PayoutStatus.UNKNOWN;
            }
            return switch (response.status().toLowerCase(Locale.ROOT)) {
                case "success" -> PayoutStatus.SUCCEEDED;
                case "failed" -> PayoutStatus.FAILED;
                case "created" -> PayoutStatus.CREATED;
                case "pending" -> PayoutStatus.PENDING;
                default -> {
                    log.warn("Statut PayDunya non reconnu pour {} : '{}'", transactionReference, response.status());
                    yield PayoutStatus.UNKNOWN;
                }
            };
        } catch (ExternalProviderException ex) {
            log.warn("Consultation du statut PayDunya impossible pour {} : {}", transactionReference, ex.getMessage());
            return PayoutStatus.UNKNOWN;
        }
    }

    private boolean isSuccess(JsonNode code) {
        return code != null && code.isTextual() && SUCCESS_CODE.equals(code.asText());
    }

    /** PayDunya attend le numéro SANS indicatif pays (ex. 90123456 pour le Togo). */
    private String toLocalNumber(String phoneNumber) {
        String digits = phoneNumber.replaceAll("\\D", "");
        return digits.length() > 8 && digits.startsWith(TOGO_COUNTRY_CODE) ? digits.substring(TOGO_COUNTRY_CODE.length()) : digits;
    }
}