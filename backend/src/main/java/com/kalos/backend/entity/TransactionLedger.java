package com.kalos.backend.entity;

import com.kalos.backend.enums.LedgerAccountCode;
import com.kalos.backend.enums.LedgerEntryType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.math.BigDecimal;

/**
 * Grand livre comptable interne (ledger) : chaque mouvement de fonds ou de commission lié
 * à une transaction génère ici une écriture immuable. Permet la réconciliation financière
 * et sert de source de vérité indépendante des statuts métier de Transaction.
 *
 * Convention : pour une transaction nominale complète, on attend au minimum
 * un DEBIT sur USDT_HOLDING (réception crypto), un CREDIT sur COMMISSION_REVENUE,
 * et un DEBIT sur FCFA_PAYOUT (versement Mobile Money).
 */
@Entity
@Table(
        name = "transaction_ledgers",
        indexes = {
                @Index(name = "idx_ledger_transaction", columnList = "transaction_id"),
                @Index(name = "idx_ledger_account_code", columnList = "account_code")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(callSuper = true)
public class TransactionLedger extends BaseAuditableEntity {

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "transaction_id", nullable = false)
    private Transaction transaction;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "entry_type", nullable = false, length = 10)
    private LedgerEntryType entryType;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "account_code", nullable = false, length = 30)
    private LedgerAccountCode accountCode;

    @NotNull
    @Positive
    @Column(name = "amount", nullable = false, precision = 19, scale = 6)
    private BigDecimal amount;

    /** Devise de l'écriture : "USDT" ou "XOF" selon le compte concerné. */
    @NotBlank
    @Column(name = "currency", nullable = false, length = 10)
    private String currency;

    /** Solde du compte après application de cette écriture, si le solde est suivi (traçabilité renforcée). */
    @Column(name = "balance_after", precision = 19, scale = 6)
    private BigDecimal balanceAfter;

    @Column(name = "description", length = 255)
    private String description;
}