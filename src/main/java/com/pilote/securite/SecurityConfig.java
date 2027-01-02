package com.pilote.securite;

import com.pilote.securite.jwt.AuthAccessDeniedHandler;
import com.pilote.securite.jwt.AuthEntryPointJwt;
import com.pilote.securite.jwt.AuthTokenFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

/**
 * Configuration Spring Security de PILOTE.
 *
 * <p>Chaîne de traitement d'une requête :</p>
 * <pre>
 * Requête HTTP
 *   -> filtre CORS (origine Angular uniquement)
 *   -> AuthTokenFilter (lit/valide le JWT, recharge l'utilisateur, pose le contexte)
 *   -> authorizationHttpRequests (routes publiques vs authentifiées)
 *   -> contrôleur + @PreAuthorize (rôle global DIRECTION/COLLABORATEUR/CLIENT)
 *   -> service (contrôle du rôle projet, règles RG)
 * </pre>
 *
 * <p>Aucune session serveur : le jeton JWT est la seule preuve d'identité
 * (STATELESS), les mots de passe sont encodés en BCrypt, CORS est limité à
 * l'origine du front-end lue dans la configuration.</p>
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity // Active @PreAuthorize, @PostAuthorize, etc. sur les contrôleurs/services.
public class SecurityConfig {

    private final AuthEntryPointJwt entryPointJwt;
    private final AuthAccessDeniedHandler accessDeniedHandler;
    private final AuthTokenFilter authTokenFilter;
    private final String origineCors;

    public SecurityConfig(AuthEntryPointJwt entryPointJwt,
                          AuthAccessDeniedHandler accessDeniedHandler,
                          AuthTokenFilter authTokenFilter,
                          @Value("${pilote.cors.origine:http://localhost:4200}") String origineCors) {
        this.entryPointJwt = entryPointJwt;
        this.accessDeniedHandler = accessDeniedHandler;
        this.authTokenFilter = authTokenFilter;
        this.origineCors = origineCors;
    }

    /**
     * Déclare la chaîne de filtres de sécurité HTTP.
     */
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                // API REST sans CSRF (pas de cookie de session ; jeton dans l'en-tête Bearer).
                .csrf(AbstractHttpConfigurer::disable)
                // Autorise uniquement l'origine Angular configurée (bean corsConfigurationSource).
                .cors(Customizer.withDefaults())
                // Pas de session HTTP : chaque requête est authentifiée par son JWT.
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Désactive les mécanismes par défaut inutiles pour une API JWT.
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                // Réponses 401/403 au format Problem Details.
                .exceptionHandling(exception -> exception
                        .authenticationEntryPoint(entryPointJwt)
                        .accessDeniedHandler(accessDeniedHandler))
                // Règles d'accès par URL ; les règles fines restent dans @PreAuthorize.
                .authorizeHttpRequests(auth -> auth
                        // Connexion et documentation OpenAPI accessibles sans jeton.
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/login").permitAll()
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**",
                                "/error").permitAll()
                        // Toute autre route exige un jeton valide (et un compte actif).
                        .anyRequest().authenticated())
                // Le filtre JWT s'exécute avant l'authentification par mot de passe standard.
                .addFilterBefore(authTokenFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    /**
     * Encodeur BCrypt des mots de passe (provisoires et définitifs).
     * BCrypt intègre un sel aléatoire et un facteur de coût : deux mots de passe
     * identiques n'ont pas la même empreinte en base.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Politique CORS : seule l'origine du front-end Angular est autorisée.
     * Les en-têtes Authorization et Content-Type sont acceptés ; Location est
     * exposé pour que le front puisse lire l'URL d'une ressource créée (201).
     */
    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(List.of(origineCors));
        configuration.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept"));
        configuration.setExposedHeaders(List.of("Location"));
        // Le jeton est envoyé dans l'en-tête Authorization, pas dans un cookie : credentials false.
        configuration.setAllowCredentials(false);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
