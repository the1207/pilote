package com.pilote.compte.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Corps de POST /api/v1/auth/login : {"username","password"}.
 */
public record LoginRequest(
        @NotBlank(message = "Le nom d'utilisateur est obligatoire")
        String username,
        @NotBlank(message = "Le mot de passe est obligatoire")
        String password
) {
}
