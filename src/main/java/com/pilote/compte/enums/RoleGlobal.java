package com.pilote.compte.enums;

/**
 * Rôle global porté par le compte utilisateur et par le jeton JWT.
 *
 * <p>Il est distinct du rôle sur un projet (RoleProjet) qui est lu en base dans
 * la table des membres du projet. Un même collaborateur peut donc être chef sur
 * un projet et membre sur un autre.</p>
 */
public enum RoleGlobal {
    /** Membres de la direction : gestion des comptes, clients, audit, tous les projets. */
    DIRECTION,
    /** Salariés de NUMERIA : accès uniquement aux projets dont ils sont membres. */
    COLLABORATEUR,
    /** Contact d'une organisation cliente invité par la direction. */
    CLIENT
}
