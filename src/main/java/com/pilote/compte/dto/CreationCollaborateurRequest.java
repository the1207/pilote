package com.pilote.compte.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Corps de POST /api/v1/collaborateurs (rôle DIRECTION).
 *
 * @param matricule     matricule unique du collaborateur
 * @param nom           nom de famille
 * @param prenom        prénom
 * @param email         adresse électronique unique
 * @param poste         poste occupé
 * @param capaciteHebdo capacité hebdomadaire en heures (40 si absent)
 */
public record CreationCollaborateurRequest(
        @NotBlank(message = "Le matricule est obligatoire")
        @Size(max = 50, message = "Le matricule ne doit pas dépasser 50 caractères")
        String matricule,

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
