package com.kalos.backend.util;

import com.kalos.backend.enums.LedgerAccountCode;
import com.kalos.backend.enums.LedgerEntryType;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/** Calculs de grand livre autour de REFUND_PAYABLE. Pur : BigDecimal uniquement, une devise à la fois. */
public final class RefundLedgerMath {

    public record OpenDebt(String currency, BigDecimal amount) {
    }

    private RefundLedgerMath() {
    }

    /** Créance ouverte = crédits - débits sur REFUND_PAYABLE, par devise. Vide si rien n'est dû ; erreur si deux devises sont ouvertes. */
    public static Optional<OpenDebt> openRefundPayable(Collection<LedgerLineDraft> lines) {
        Map<String, BigDecimal> net = new TreeMap<>();
        for (LedgerLineDraft l : lines) {
            if (l.account() != LedgerAccountCode.REFUND_PAYABLE) {
                continue;
            }
            BigDecimal signed = l.type() == LedgerEntryType.CREDIT ? l.amount() : l.amount().negate();
            net.merge(l.currency(), signed, BigDecimal::add);
        }
        List<Map.Entry<String, BigDecimal>> open = net.entrySet().stream().filter(e -> e.getValue().signum() > 0).toList();
        if (open.isEmpty()) {
            return Optional.empty();
        }
        if (open.size() > 1) {
            throw new IllegalStateException("Créances REFUND_PAYABLE ouvertes dans plusieurs devises");
        }
        return Optional.of(new OpenDebt(open.get(0).getKey(), open.get(0).getValue()));
    }

    /**
     * DEBIT REFUND_PAYABLE (la dette disparaît) / CREDIT du compte par lequel la valeur est sortie.
     * Flux 2 : FCFA rendus par Mobile Money (FCFA_PAYOUT). Flux 1 : USDT rendus on-chain (USDT_HOLDING). Hypothèse H8.
     */
    public static List<LedgerLineDraft> settlementDrafts(boolean flux2, OpenDebt debt) {
        String expectedCurrency = flux2 ? "XOF" : "USDT";
        if (!expectedCurrency.equals(debt.currency())) {
            throw new IllegalStateException("Devise de créance inattendue pour ce flux : " + debt.currency());
        }
        LedgerAccountCode counter = flux2 ? LedgerAccountCode.FCFA_PAYOUT : LedgerAccountCode.USDT_HOLDING;
        List<LedgerLineDraft> drafts = List.of(
            new LedgerLineDraft(LedgerEntryType.DEBIT, LedgerAccountCode.REFUND_PAYABLE, debt.currency(), debt.amount()),
            new LedgerLineDraft(LedgerEntryType.CREDIT, counter, debt.currency(), debt.amount()));
        if (!isBalanced(drafts)) {
            throw new IllegalStateException("Écritures de remboursement déséquilibrées");
        }
        return drafts;
    }

    /** Débits = crédits par devise, montants > 0, comptes cohérents avec la devise. */
    public static boolean isBalanced(Collection<LedgerLineDraft> lines) {
        if (lines.isEmpty()) {
            return false;
        }
        Map<String, BigDecimal> balance = new TreeMap<>();
        for (LedgerLineDraft l : lines) {
            if (l.amount() == null || l.amount().signum() <= 0 || !currencyMatchesAccount(l)) {
                return false;
            }
            BigDecimal signed = l.type() == LedgerEntryType.DEBIT ? l.amount() : l.amount().negate();
            balance.merge(l.currency(), signed, BigDecimal::add);
        }
        return balance.values().stream().allMatch(v -> v.signum() == 0);
    }

    private static boolean currencyMatchesAccount(LedgerLineDraft l) {
        return switch (l.account()) {
            case USDT_HOLDING, NETWORK_FEE_EXPENSE -> "USDT".equals(l.currency());
            case FCFA_PAYOUT, FCFA_COLLECTION -> "XOF".equals(l.currency());
            case COMMISSION_REVENUE, REFUND_PAYABLE -> "XOF".equals(l.currency()) || "USDT".equals(l.currency());
        };
    }
}