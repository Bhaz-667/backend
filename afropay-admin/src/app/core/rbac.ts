import { Role } from './models';

/**
 * Miroir strict des autorités du back-office Spring (AdminAuthorities / AdminRole).
 * Aucune hiérarchie implicite : un rôle absent d'une permission ne l'obtient pas.
 */
export type Permission =
  | 'dashboard.read'
  | 'transactions.read'
  | 'transactions.resolve'
  | 'transactions.note'
  | 'config.read'
  | 'config.update'
  | 'users.manage'
  | 'simulator.use';

export interface RoleDefinition {
  label: string;
  summary: string;
  tone: 'navy' | 'blue' | 'violet' | 'slate';
}

export const ROLE_DEFINITIONS: Record<Role, RoleDefinition> = {
  SUPER_ADMIN: {
    label: 'Super administrateur',
    summary: 'Accès complet : résolution financière, configuration et comptes administrateurs.',
    tone: 'navy'
  },
  FINANCE_OPERATOR: {
    label: 'Opérateur finance',
    summary: 'Résolution des transactions, remboursements et notes internes.',
    tone: 'blue'
  },
  COMPLIANCE_OFFICER: {
    label: 'Officier conformité',
    summary: 'Lecture des dossiers, notes internes et historique des opérations.',
    tone: 'violet'
  },
  SUPPORT_READ_ONLY: {
    label: 'Support (lecture seule)',
    summary: 'Consultation uniquement : aucune action financière, aucune note, configuration en lecture.',
    tone: 'slate'
  }
};

export interface PermissionDefinition {
  label: string;
  description: string;
  roles: Role[];
}

export const PERMISSION_DEFINITIONS: Record<Permission, PermissionDefinition> = {
  'dashboard.read': {
    label: 'Consulter le tableau de bord',
    description: 'Résumé, volumes, soldes et santé des fournisseurs.',
    roles: ['SUPER_ADMIN', 'FINANCE_OPERATOR', 'COMPLIANCE_OFFICER', 'SUPPORT_READ_ONLY']
  },
  'transactions.read': {
    label: 'Consulter les transactions',
    description: 'Liste, détail, historique admin, ledger, webhooks et notes.',
    roles: ['SUPER_ADMIN', 'FINANCE_OPERATOR', 'COMPLIANCE_OFFICER', 'SUPPORT_READ_ONLY']
  },
  'transactions.resolve': {
    label: 'Résoudre les transactions',
    description: 'Forcer COMPLETED/remboursement, enregistrer une preuve, réconcilier.',
    roles: ['SUPER_ADMIN', 'FINANCE_OPERATOR']
  },
  'transactions.note': {
    label: 'Ajouter une note interne',
    description: 'Note horodatée et auditée, sans effet financier.',
    roles: ['SUPER_ADMIN', 'FINANCE_OPERATOR', 'COMPLIANCE_OFFICER']
  },
  'config.read': {
    label: 'Consulter la configuration',
    description: 'Paramètres de la liste blanche et historique des modifications.',
    roles: ['SUPER_ADMIN', 'FINANCE_OPERATOR', 'COMPLIANCE_OFFICER', 'SUPPORT_READ_ONLY']
  },
  'config.update': {
    label: 'Modifier la configuration',
    description: 'PATCH avec motif obligatoire, journalisé dans l’audit.',
    roles: ['SUPER_ADMIN']
  },
  'users.manage': {
    label: 'Gérer les comptes administrateurs',
    description: 'Création, rôles, suspension, réactivation, reset TOTP et mot de passe.',
    roles: ['SUPER_ADMIN']
  },
  'simulator.use': {
    label: 'Utiliser le simulateur Mobile Money',
    description: 'Outil de test disponible uniquement avec le profil back-end mock-mm.',
    roles: ['SUPER_ADMIN', 'FINANCE_OPERATOR', 'COMPLIANCE_OFFICER', 'SUPPORT_READ_ONLY']
  }
};

export const ROLE_ORDER: Role[] = ['SUPER_ADMIN', 'FINANCE_OPERATOR', 'COMPLIANCE_OFFICER', 'SUPPORT_READ_ONLY'];

export function roleLabel(role: string): string {
  return isKnownRole(role) ? ROLE_DEFINITIONS[role].label : role;
}

export function isKnownRole(role: string): role is Role {
  return (ROLE_ORDER as string[]).includes(role);
}

export function primaryRole(roles: readonly string[] | null | undefined): Role | null {
  if (!roles) return null;
  return ROLE_ORDER.find(r => roles.includes(r)) ?? null;
}

export function can(roles: readonly string[] | null | undefined, permission: Permission): boolean {
  if (!roles) return false;
  return PERMISSION_DEFINITIONS[permission].roles.some(role => roles.includes(role));
}

/** Résumé lisible des restrictions effectives pour le bandeau de rôle. */
export function restrictionsFor(roles: readonly string[] | null | undefined): string {
  const active = roles ?? [];
  const restrictions: string[] = [];
  if (!can(active, 'transactions.resolve')) restrictions.push('actions financières masquées');
  if (!can(active, 'transactions.note')) restrictions.push('ajout de notes masqué');
  if (!can(active, 'config.update')) restrictions.push('configuration en lecture seule');
  if (!can(active, 'users.manage')) restrictions.push('comptes admin masqués');
  return restrictions.length === 0 ? 'Accès complet' : restrictions.join(' · ');
}
