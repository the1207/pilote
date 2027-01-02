package com.pilote.compte.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Corps de POST /api/v1/organisations/{id}/contacts (rôle DIRECTION).
 * Crée un compte CLIENT avec un mot de passe provisoire.
 *
 * @param nom      nom du contact
 * @param prenom   prénom du contact
 * @param email    email unique du contact
 * @param username identifiant de connexion unique (ex. client.tsevie)
 */
public record CreationContactRequest(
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

        @NotBlank(message = "Le nom d'utilisateur est obligatoire")
        @Size(max = 100, message = "Le nom d'utilisateur ne doit pas dépasser 100 caractères")
        @Pattern(regexp = "[A-Za-z0-9._-]+",
                message = "Le nom d'utilisateur ne peut contenir que lettres, chiffres, point, tiret et underscore")
        String username
) {
}
