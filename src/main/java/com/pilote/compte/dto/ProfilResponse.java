package com.pilote.compte.dto;

import com.pilote.compte.enums.RoleGlobal;

/**
 * Réponse 200 de GET /api/v1/me : profil de l'utilisateur authentifié.
 *
 * @param username   identifiant de connexion
 * @param roleGlobal rôle global du compte
 * @param matricule  matricule du collaborateur, null pour un contact client
 * @param nomComplet prénom + nom
 */
public record ProfilResponse(
        String username,
        RoleGlobal roleGlobal,
        String matricule,
        String nomComplet
) {
}
