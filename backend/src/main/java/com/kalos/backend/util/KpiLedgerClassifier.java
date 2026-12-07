package com.kalos.backend.util;

import com.kalos.backend.enums.LedgerAccountCode;
import com.kalos.backend.enums.LedgerEntryType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Classe une ligne de grand livre d'une transaction COMPLETED dans un indicateur, par devise.
 * UNE seule table de convention (hypothèse H10 : débit = valeur reçue, crédit = valeur sortie sur les comptes
 * de trésorerie ; crédit = produit sur COMMISSION_REVENUE). Si la convention du dépôt diffère, c'est ici qu'on corrige.
 * Les lignes dont la devise ne correspond pas au compte sont ignorées, jamais converties ni additionnées.
 */
public final class KpiLedgerClassifier {

    public enum Bucket { COLLECTED_XOF, PAID_OUT_XOF, COLLECTED_USDT, PAID_OUT_USDT, COMMISSION_XOF, COMMISSION_USDT }

    public record Contribution(Bucket bucket, int sign) {
    }

    public record Totals(BigDecimal collectedXof, BigDecimal paidOutXof, BigDecimal collectedUsdt, BigDecimal paidOutUsdt,
                         BigDecimal commissionXof, BigDecimal commissionUsdt, int skippedLines) {
        public static Totals zero() {
            BigDecimal z = BigDecimal.ZERO;
            return new Totals(z, z, z, z, z, z, 0);
        }
    }

    public record DailyLine(LocalDate day, LedgerLineDraft line) {
    }

    private KpiLedgerClassifier() {
    }

    public static Optional<Contribution> classify(LedgerAccountCode account, LedgerEntryType type, String currency) {
        boolean debit = type == LedgerEntryType.DEBIT;
        boolean xof = "XOF".equals(currency);
        boolean usdt = "USDT".equals(currency);
        return switch (account) {
            case FCFA_COLLECTION -> xof && debit ? Optional.of(new Contribution(Bucket.COLLECTED_XOF, 1)) : Optional.empty();
            case FCFA_PAYOUT -> xof && !debit ? Optional.of(new Contribution(Bucket.PAID_OUT_XOF, 1)) : Optional.empty();
            case USDT_HOLDING -> {
                if (!usdt) yield Optional.empty();
                yield Optional.of(new Contribution(debit ? Bucket.COLLECTED_USDT : Bucket.PAID_OUT_USDT, 1));
            }
            case COMMISSION_REVENUE -> {
                if (!xof && !usdt) yield Optional.empty();
                yield Optional.of(new Contribution(xof ? Bucket.COMMISSION_XOF : Bucket.COMMISSION_USDT, debit ? -1 : 1));
            }
            default -> Optional.empty();
        };
    }

    public static Totals aggregate(Collection<LedgerLineDraft> lines) {
        BigDecimal[] sums = new BigDecimal[Bucket.values().length];
        Arrays.fill(sums, BigDecimal.ZERO);
        int skipped = 0;
        for (LedgerLineDraft l : lines) {
            Optional<Contribution> c = classify(l.account(), l.type(), l.currency());
            if (c.isEmpty() || l.amount() == null) {
                skipped++;
                continue;
            }
            BigDecimal signed = c.get().sign() < 0 ? l.amount().negate() : l.amount();
            sums[c.get().bucket().ordinal()] = sums[c.get().bucket().ordinal()].add(signed);
        }
        return new Totals(sums[Bucket.COLLECTED_XOF.ordinal()], sums[Bucket.PAID_OUT_XOF.ordinal()],
            sums[Bucket.COLLECTED_USDT.ordinal()], sums[Bucket.PAID_OUT_USDT.ordinal()],
            sums[Bucket.COMMISSION_XOF.ordinal()], sums[Bucket.COMMISSION_USDT.ordinal()], skipped);
    }

    /** Série journalière continue de {@code from} à {@code to} inclus : les jours sans mouvement valent zéro. */
    public static Map<LocalDate, Totals> dailySeries(LocalDate from, LocalDate to, Collection<DailyLine> lines) {
        Map<LocalDate, List<LedgerLineDraft>> byDay = new TreeMap<>();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            byDay.put(d, new ArrayList<>());
        }
        for (DailyLine dl : lines) {
            List<LedgerLineDraft> bucket = byDay.get(dl.day());
            if (bucket != null) {
                bucket.add(dl.line());
            }
        }
        Map<LocalDate, Totals> out = new TreeMap<>();
        byDay.forEach((d, l) -> out.put(d, aggregate(l)));
        return out;
    }
}