package com.pilote.compte.api;

import com.pilote.compte.dto.ProfilResponse;
import com.pilote.compte.service.AuthentificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Profil de l'utilisateur connecté : GET /api/v1/me.
 * Route imposée par le contrat d'API (200 en cas de succès, 401 sans jeton valide).
 */
@RestController
@RequestMapping("/api/v1/me")
@Tag(name = "Profil", description = "Profil de l'utilisateur authentifié")
public class MeApi {

    private final AuthentificationService authentificationService;

    public MeApi(AuthentificationService authentificationService) {
        this.authentificationService = authentificationService;
    }

    @GetMapping
    @Operation(summary = "Mon profil", description = "Retourne username, roleGlobal, matricule et nomComplet")
    public ProfilResponse moi(Authentication authentication) {
        // Le username vient du JWT validé (SecurityContext), pas d'un paramètre client.
        return authentificationService.profil(authentication.getName());
    }
}
