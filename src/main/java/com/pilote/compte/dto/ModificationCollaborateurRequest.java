package com.pilote.compte.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Corps de PUT /api/v1/collaborateurs/{matricule} (rôle DIRECTION).
 * Le matricule n'est pas modifiable : il sert d'identifiant fonctionnel.
 */
public record ModificationCollaborateurRequest(
        @NotBlank(message = "Le nom est obligatoire")
        @Size(max = 100, message = "Le nom ne doit pas dépasser 100 caractères")
        String nom,

        @NotBlank(message = "Le prénom est obligatoire")
        @Size(max = 100, message = "Le prénom ne doit pas dépasser 100 caractères")
        String prenom,

        @NotBlank(message = "L'email est obligatoire")
        @Email(message = "L'email n'est pas valide")
        @Size(max = 255, message = "L'email ne doit pas dépasser 255 caractères")
        String email,

        @NotBlank(message = "Le poste est obligatoire")
        @Size(max = 150, message = "Le poste ne doit pas dépasser 150 caractères")
        String poste,

        @Min(value = 1, message = "La capacité hebdomadaire doit être au moins 1 heure")
        Integer capaciteHebdo
) {
}
