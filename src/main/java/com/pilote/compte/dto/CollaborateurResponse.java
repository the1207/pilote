package com.pilote.compte.dto;

/**
 * DTO de sortie d'un collaborateur (jamais l'entité JPA, jamais le mot de passe).
 */
public record CollaborateurResponse(
        Long id,
        String matricule,
        String username,
        String nom,
        String prenom,
        String email,
        String poste,
        int capaciteHebdo,
        boolean actif
) {
}
