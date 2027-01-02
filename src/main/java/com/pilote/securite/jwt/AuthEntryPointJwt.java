package com.pilote.securite.jwt;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Point d'entrée d'authentification : appelé par Spring Security quand une
 * requête non authentifiée (jeton absent/invalide/expiré ou compte désactivé)
 * vise une ressource protégée. Renvoie un Problem Details JSON en 401.
 */
@Component
public class AuthEntryPointJwt implements AuthenticationEntryPoint {

    private final ObjectMapper objectMapper;

    public AuthEntryPointJwt(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response,
                         AuthenticationException authException) throws IOException, ServletException {
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType("application/problem+json");
        response.setCharacterEncoding("UTF-8");

        // Construction manuelle du Problem Details (hors DispatcherServlet).
        Map<String, Object> probleme = new LinkedHashMap<>();
        probleme.put("type", "https://pilote.numeria.tg/erreurs/non-authentifie");
        probleme.put("title", "Authentification requise");
        probleme.put("status", HttpStatus.UNAUTHORIZED.value());
        probleme.put("detail", "Jeton absent, invalide, expiré ou compte désactivé");
        probleme.put("instance", request.getRequestURI());

        response.getWriter().write(objectMapper.writeValueAsString(probleme));
    }
}
