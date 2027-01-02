package com.pilote.securite.jwt;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Gestionnaire d'accès refusé au niveau du filtre de sécurité (403 Problem Details).
 * Le gestionnaire global GestionnaireErreurs couvre les refus levés dans les
 * contrôleurs (@PreAuthorize) ; celui-ci couvre les refus levés plus tôt.
 */
@Component
public class AuthAccessDeniedHandler implements AccessDeniedHandler {

    private final ObjectMapper objectMapper;

    public AuthAccessDeniedHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response,
                       AccessDeniedException accessDeniedException) throws IOException, ServletException {
        response.setStatus(HttpStatus.FORBIDDEN.value());
        response.setContentType("application/problem+json");
        response.setCharacterEncoding("UTF-8");

        Map<String, Object> probleme = new LinkedHashMap<>();
        probleme.put("type", "https://pilote.numeria.tg/erreurs/acces-refuse");
        probleme.put("title", "Accès refusé");
        probleme.put("status", HttpStatus.FORBIDDEN.value());
        probleme.put("detail", "Vous n'avez pas les droits nécessaires pour cette opération");
        probleme.put("instance", request.getRequestURI());

        response.getWriter().write(objectMapper.writeValueAsString(probleme));
    }
}
