package com.kalos.backend.util;

import com.kalos.backend.enums.MobileMoneyOperator;
import com.kalos.backend.exception.UnsupportedPhoneNumberException;

import java.util.Set;

/**
 * Déduit automatiquement l'opérateur Mobile Money à partir du préfixe d'un numéro togolais
 * au format E.164 (+228XXXXXXXX). Plan de numérotation ARCEP en vigueur :
 * - Yas / Togocom (marque commerciale "Mixx by Yas") : préfixes 90, 91, 92, 93
 * - Moov Africa Togo : préfixes 96, 97, 98, 99
 *
 * LIMITE ASSUMÉE ET DOCUMENTÉE : depuis l'ouverture de la portabilité du numéro au Togo
 * en 2024, un abonné peut avoir conservé son numéro (et donc son préfixe d'origine) en
 * changeant réellement d'opérateur. Cette détection reste donc une heuristique fondée sur
 * l'attribution d'origine du préfixe, pas une garantie absolue de l'opérateur réel du
 * bénéficiaire au moment de la transaction. C'est un compromis UX assumé (zéro saisie
 * manuelle) : à mentionner comme limite connue dans le mémoire, avec en piste d'évolution
 * une vérification HLR/API opérateur si une fiabilité à 100% devenait nécessaire.
 */
public final class MobileMoneyOperatorDetector {

    private static final String TOGO_COUNTRY_CODE = "+228";
    private static final int TOGO_NATIONAL_NUMBER_LENGTH = 8;

    private static final Set<String> YAS_PREFIXES = Set.of("90", "91", "92", "93");
    private static final Set<String> MOOV_AFRICA_PREFIXES = Set.of("96", "97", "98", "99");

    private MobileMoneyOperatorDetector() {
    }

    /**
     * @param e164PhoneNumber numéro déjà validé au format E.164 par InitiateTransactionRequest
     *                        (garanti non-null et conforme au pattern @Pattern à ce stade).
     * @throws UnsupportedPhoneNumberException si l'opérateur ne peut pas être déterminé
     *         (numéro hors Togo, ou préfixe hors plan de numérotation mobile connu).
     */
    public static MobileMoneyOperator detect(String e164PhoneNumber) {
        if (!e164PhoneNumber.startsWith(TOGO_COUNTRY_CODE)) {
            throw new UnsupportedPhoneNumberException(
                    "Seuls les numéros togolais (+228) sont actuellement pris en charge pour la détection automatique de l'opérateur Mobile Money.");
        }

        String nationalNumber = e164PhoneNumber.substring(TOGO_COUNTRY_CODE.length());
        if (nationalNumber.length() != TOGO_NATIONAL_NUMBER_LENGTH) {
            throw new UnsupportedPhoneNumberException(
                    "Le numéro togolais fourni ne comporte pas les 8 chiffres attendus après l'indicatif +228.");
        }

        String prefix = nationalNumber.substring(0, 2);

        if (YAS_PREFIXES.contains(prefix)) {
            return MobileMoneyOperator.MIXX_BY_YAS;
        }
        if (MOOV_AFRICA_PREFIXES.contains(prefix)) {
            return MobileMoneyOperator.MOOV_AFRICA;
        }

        throw new UnsupportedPhoneNumberException(
                "Impossible de déterminer l'opérateur Mobile Money pour le préfixe '" + prefix
                        + "' : ce préfixe n'appartient à aucune plage mobile connue (Yas : 90-93, Moov Africa : 96-99).");
    }
}