package com.kalos.backend.mapper;

import com.kalos.backend.dto.response.MobileMoneyToCryptoInitiationResponse;
import com.kalos.backend.dto.response.MobileMoneyToCryptoStatusResponse;
import com.kalos.backend.entity.CryptoNetwork;
import com.kalos.backend.entity.Transaction;
import com.kalos.backend.enums.TransactionStatus;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/** À appeler dans une transaction (accès à cryptoNetwork, chargé en lazy). */
@Component
public class MobileMoneyToCryptoMapper {

    public MobileMoneyToCryptoInitiationResponse toInitiationResponse(Transaction t) {
        BigDecimal fee = t.getAmountUsdt().subtract(t.getCommissionUsdt()).subtract(t.getNetPayoutUsdt());
        return new MobileMoneyToCryptoInitiationResponse(
                t.getReference(), t.getStatus(), t.getAmountFcfa(), t.getCryptoNetwork().getNetworkCode(),
                t.getExchangeRateApplied(), t.getAmountUsdt(), t.getCommissionUsdt(), fee, t.getNetPayoutUsdt(),
                t.getReceptionAddress(), t.getMobileMoneyOperator(), t.getExpiresAt(), t.getCreatedAt());
    }

    public MobileMoneyToCryptoStatusResponse toStatusResponse(Transaction t) {
        CryptoNetwork network = t.getCryptoNetwork();
        String explorerUrl = (t.getOnChainTxHash() != null && network.getExplorerUrlTemplate() != null)
                ? network.getExplorerUrlTemplate().replace("{txHash}", t.getOnChainTxHash()) : null;
        return new MobileMoneyToCryptoStatusResponse(
                t.getReference(), t.getStatus(), publicMessage(t.getStatus()), t.getAmountFcfa(),
                network.getNetworkCode(), t.getNetPayoutUsdt(), t.getReceptionAddress(), t.getOnChainTxHash(),
                explorerUrl, t.getExpiresAt(), t.getCompletedAt(), t.getCreatedAt());
    }

    static String publicMessage(TransactionStatus status) {
        return switch (status) {
            case AWAITING_MOBILE_MONEY_PAYMENT -> "Validez le paiement sur votre téléphone.";
            case MOBILE_MONEY_PAYMENT_DETECTED -> "Paiement en cours de validation par votre opérateur.";
            case MOBILE_MONEY_PAYMENT_CONFIRMED, CRYPTO_PAYOUT_PROCESSING -> "Paiement reçu. Envoi de vos USDT en cours.";
            case COMPLETED -> "Vos USDT ont été envoyés.";
            case EXPIRED -> "Le délai de paiement est dépassé. Aucun montant n'a été débité.";
            case CANCELLED, FAILED -> "La transaction n'a pas abouti. Aucun montant n'a été débité.";
            case REFUNDED -> "La transaction n'a pas pu être finalisée. Votre remboursement est en cours de traitement.";
            default -> "Transaction en cours.";
        };
    }
}