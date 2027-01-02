package com.pilote.securite.jwt;

import com.pilote.securite.UserDetailsImpl;
import com.pilote.securite.UtilisateurDetailsService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Filtre JWT exécuté une seule fois par requête, avant les filtres standards.
 *
 * <p>Étapes (interaction complète) :</p>
 * <ol>
 *   <li>lit l'en-tête Authorization et extrait le jeton après "Bearer " ;</li>
 *   <li>vérifie signature/expiration via JwtUtils ;</li>
 *   <li>recharge l'utilisateur depuis la base via UtilisateurDetailsService ;</li>
 *   <li>contrôle que le compte est actif (RG21 : un jeton encore valide d'un
 *       compte désactivé est refusé) ;</li>
 *   <li>pose l'authentification dans le SecurityContext, ce qui alimente les
 *       règles @PreAuthorize et permet aux services de connaître l'auteur ;</li>
 *   <li>poursuit la chaîne de filtres, ou laisse la requête non authentifiée
 *       (elle finira en 401 via AuthEntryPointJwt si la route est protégée).</li>
 * </ol>
 */
@Component
public class AuthTokenFilter extends OncePerRequestFilter {

    private static final Logger journal = LoggerFactory.getLogger(AuthTokenFilter.class);

    private final JwtUtils jwtUtils;
    private final UtilisateurDetailsService utilisateurDetailsService;

    public AuthTokenFilter(JwtUtils jwtUtils, UtilisateurDetailsService utilisateurDetailsService) {
        this.jwtUtils = jwtUtils;
        this.utilisateurDetailsService = utilisateurDetailsService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {
        try {
            // 1. Extraction du jeton depuis "Authorization: Bearer <token>".
            String token = extraireJeton(request);

            // 2. On n'authentifie que si un jeton valide est présent et si le contexte est vide.
            if (token != null && jwtUtils.estValide(token)
                    && SecurityContextHolder.getContext().getAuthentication() == null) {

                // 3. Le username est le sujet du jeton.
                String username = jwtUtils.extraireUsername(token);

                // 4. Rechargement frais depuis la base : rôle et état actif à jour.
                UserDetails userDetails = utilisateurDetailsService.loadUserByUsername(username);

                // 5. RG21 : un compte désactivé est refusé même avec un JWT non expiré.
                if (userDetails instanceof UserDetailsImpl details && details.isEnabled()) {
                    UsernamePasswordAuthenticationToken authentification =
                            new UsernamePasswordAuthenticationToken(
                                    userDetails,            // principal = UserDetailsImpl
                                    null,                   // pas de credentials après auth
                                    userDetails.getAuthorities());
                    authentification.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    // 6. Publication dans le contexte de sécurité de la requête.
                    SecurityContextHolder.getContext().setAuthentication(authentification);
                } else {
                    // Compte inactif : on ne pose aucune authentification -> 401 sur route protégée.
                    journal.debug("Tentative d'accès avec un compte désactivé : {}", username);
                }
            }
        } catch (Exception ex) {
            // Jeton valide mais utilisateur supprimé/introuvable : on reste non authentifié.
            SecurityContextHolder.clearContext();
            journal.debug("Impossible d'établir l'authentification JWT : {}", ex.getMessage());
        }

        // 7. On transmet toujours la requête à la suite de la chaîne (contrôleurs ou 401/403).
        filterChain.doFilter(request, response);
    }

    /**
     * Lit l'en-tête Authorization et retourne le jeton sans "Bearer ", ou null.
     */
    private String extraireJeton(HttpServletRequest request) {
        String enTete = request.getHeader("Authorization");
        if (StringUtils.hasText(enTete) && enTete.startsWith("Bearer ")) {
            return enTete.substring(7);
        }
        return null;
    }
}
