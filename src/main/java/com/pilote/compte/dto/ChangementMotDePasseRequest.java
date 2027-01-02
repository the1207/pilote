package com.pilote.compte.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Corps de POST /api/v1/auth/password.
 *
 * <p>Règles de robustesse imposées : au moins 10 caractères, une majuscule
 * et un chiffre. Les contrôles sont faits par Bean Validation (réponse 400
 * avec la propriété "erreurs" en cas de violation).</p>
 */
public record ChangementMotDePasseRequest(
        @NotBlank(message = "Le mot de passe actuel est obligatoire")
        String currentPassword,

        @NotBlank(message = "Le nouveau mot de passe est obligatoire")
        @Size(min = 10, message = "Le nouveau mot de passe doit contenir au moins 10 caractères")
        @Pattern(regexp = ".*[A-Z].*", message = "Le nouveau mot de passe doit contenir au moins une majuscule")
        @Pattern(regexp = ".*\\d.*", message = "Le nouveau mot de passe doit contenir au moins un chiffre")
        String newPassword
) {
}
