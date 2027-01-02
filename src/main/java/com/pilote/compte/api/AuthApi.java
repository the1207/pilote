package com.pilote.compte.api;

import com.pilote.compte.dto.ChangementMotDePasseRequest;
import com.pilote.compte.dto.LoginRequest;
import com.pilote.compte.dto.LoginResponse;
import com.pilote.compte.service.AuthentificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * API d'authentification (S1).
 *
 * <p>POST /api/v1/auth/login est publique (permitAll dans SecurityConfig).
 * POST /api/v1/auth/password exige un JWT valide ; le username est lu dans le
 * SecurityContext rempli par AuthTokenFilter, jamais envoyé dans le corps.</p>
 */
@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Authentification", description = "Connexion JWT et changement de mot de passe")
public class AuthApi {

    private final AuthentificationService authentificationService;

    public AuthApi(AuthentificationService authentificationService) {
        this.authentificationService = authentificationService;
    }

    /**
     * Authentifie l'utilisateur et renvoie le jeton JWT.
     * 200 en cas de succès, 401 si identifiants faux ou compte désactivé,
     * 400 si le corps est invalide (champs manquants).
     */
    @PostMapping("/login")
    @Operation(summary = "Connexion", description = "Retourne accessToken, expiresIn et mustChangePassword")
    public LoginResponse connecter(@Valid @RequestBody LoginRequest requete) {
        return authentificationService.connecter(requete);
    }

    /**
     * Change le mot de passe de l'utilisateur authentifié.
     * 204 si le changement réussit ; 400 si le nouveau mot de passe ne respecte
     * pas la politique ; 401 si le mot de passe actuel est incorrect.
     */
    @PostMapping("/password")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Changer le mot de passe",
            description = "Nouveau mot de passe : 10 caractères minimum, une majuscule, un chiffre")
    public ResponseEntity<Void> changerMotDePasse(@Valid @RequestBody ChangementMotDePasseRequest requete,
                                                  Authentication authentication) {
        // authentication.getName() = username du sujet JWT posé par AuthTokenFilter.
        authentificationService.changerMotDePasse(authentication.getName(), requete);
        // 204 No Content : aucun corps n'est renvoyé après un changement réussi.
        return ResponseEntity.noContent().build();
    }
}
