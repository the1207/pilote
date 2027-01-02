package com.pilote.compte.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Corps de POST /api/v1/organisations (rôle DIRECTION) : {"nom","secteur"}.
 */
public record CreationOrganisationRequest(
        @NotBlank(message = "Le nom de l'organisation est obligatoire")
        @Size(max = 200, message = "Le nom ne doit pas dépasser 200 caractères")
        String nom,

        @NotBlank(message = "Le secteur est obligatoire")
        @Size(max = 150, message = "Le secteur ne doit pas dépasser 150 caractères")
        String secteur
) {
}
