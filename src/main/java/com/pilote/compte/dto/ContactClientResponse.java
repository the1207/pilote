package com.pilote.compte.dto;

/**
 * DTO de sortie d'un contact client (sans mot de passe provisoire : celui-ci
 * est transmis par courriel ou journalisé en console en développement).
 */
public record ContactClientResponse(
        Long id,
        String username,
        String nom,
        String prenom,
        String email,
        Long organisationId,
        boolean actif,
        boolean mustChangePassword
) {
}
