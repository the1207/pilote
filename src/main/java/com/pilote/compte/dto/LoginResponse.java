package com.pilote.compte.dto;

/**
 * Réponse 200 de POST /api/v1/auth/login.
 *
 * @param accessToken        jeton JWT signé (Bearer) à envoyer dans Authorization
 * @param expiresIn          durée de validité restante en secondes
 * @param mustChangePassword vrai si le mot de passe provisoire doit être changé
 */
public record LoginResponse(
        String accessToken,
        long expiresIn,
        boolean mustChangePassword
) {
}
