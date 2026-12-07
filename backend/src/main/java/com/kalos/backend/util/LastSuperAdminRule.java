package com.kalos.backend.util;

import java.util.Collection;
import java.util.UUID;

/**
 * Règle du dernier SUPER_ADMIN actif. Pure : l'appelant lui fournit la liste des SUPER_ADMIN actifs, déjà VERROUILLÉE
 * en base (lockActiveSuperAdmins), ce qui rend la décision fiable face à des opérations concurrentes.
 */
public final class LastSuperAdminRule {

    private LastSuperAdminRule() {
    }

    /**
     * @param lockedActiveSuperAdminIds identifiants de tous les SUPER_ADMIN actifs (état AVANT l'opération)
     * @param targetId                  compte visé par l'opération
     * @param targetRemainsActiveSuperAdmin vrai si, APRÈS l'opération, la cible reste SUPER_ADMIN et actif
     * @return vrai si l'opération laisserait le système sans aucun SUPER_ADMIN actif (=> à refuser)
     */
    public static boolean wouldLeaveNoActiveSuperAdmin(Collection<UUID> lockedActiveSuperAdminIds, UUID targetId,
                                                       boolean targetRemainsActiveSuperAdmin) {
        if (targetRemainsActiveSuperAdmin) {
            return false;
        }
        if (!lockedActiveSuperAdminIds.contains(targetId)) {
            return false; // la cible n'est pas un SUPER_ADMIN actif : l'opération n'en retire aucun
        }
        return lockedActiveSuperAdminIds.stream().noneMatch(id -> !id.equals(targetId));
    }
}