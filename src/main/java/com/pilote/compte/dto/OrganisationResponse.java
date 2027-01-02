package com.pilote.compte.dto;

/**
 * DTO de sortie d'une organisation cliente.
 */
public record OrganisationResponse(
        Long id,
        String nom,
        String secteur
) {
}
