package com.pilote.securite.jwt;

import com.pilote.compte.enums.RoleGlobal;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * Génération et validation des jetons JWT signés (HMAC-SHA256).
 *
 * <p>Le jeton porte le username (sujet) et le rôle global (claim "roleGlobal").
 * Sa durée de vie est plafonnée à 1 heure. La clé secrète n'est jamais écrite
 * dans le dépôt : elle provient de la variable d'environnement JWT_SECRET.</p>
 *
 * <p>Interaction : à la connexion, AuthentificationService appelle {@link #generer} ;
 * à chaque requête protégée, AuthTokenFilter appelle {@link #estValide} puis
 * {@link #extraireUsername}.</p>
 */
@Component
public class JwtUtils {

    private static final Logger journal = LoggerFactory.getLogger(JwtUtils.class);
    private static final long DUREE_MAX_MS = 3_600_000L; // 1 heure maximum (cahier des charges)

    private final String secret;
    private final long dureeValiditeMs;
    private SecretKey cle;

    public JwtUtils(@Value("${pilote.jwt.secret}") String secret,
                    @Value("${pilote.jwt.expiration-ms:3600000}") long dureeValiditeMs) {
        this.secret = secret;
        this.dureeValiditeMs = dureeValiditeMs;
    }

    /**
     * Prépare la clé HMAC et vérifie les invariants de configuration au démarrage.
     */
    @PostConstruct
    void initialiser() {
        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException(
                    "JWT_SECRET doit être défini et contenir au moins 32 caractères (256 bits)");
        }
        if (dureeValiditeMs <= 0 || dureeValiditeMs > DUREE_MAX_MS) {
            throw new IllegalStateException(
                    "La durée du jeton JWT doit être comprise entre 1 ms et 1 heure (3600000 ms)");
        }
        // Keys.hmacShaKeyFor construit une clé HS256 à partir des octets du secret.
        this.cle = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Génère un JWT signé pour un utilisateur authentifié.
     *
     * @param username identifiant de connexion (sujet du jeton)
     * @param roleGlobal rôle global à placer dans le claim "roleGlobal"
     * @return jeton compact "header.payload.signature"
     */
    public String generer(String username, RoleGlobal roleGlobal) {
        Date maintenant = new Date();
        Date expiration = new Date(maintenant.getTime() + dureeValiditeMs);
        return Jwts.builder()
                .subject(username)                          // claim "sub"
                .claim("roleGlobal", roleGlobal.name())     // rôle global lisible dans le JWT
                .issuedAt(maintenant)                       // claim "iat"
                .expiration(expiration)                     // claim "exp"
                .signWith(cle)                              // signature HS256
                .compact();
    }

    /**
     * Vérifie la signature et l'expiration du jeton.
     *
     * @param token jeton sans le préfixe "Bearer "
     * @return true si le jeton est valide et non expiré
     */
    public boolean estValide(String token) {
        try {
            // parseSignedClaims vérifie la signature et lève ExpiredJwtException si expiré.
            Jwts.parser().verifyWith(cle).build().parseSignedClaims(token);
            return true;
        } catch (JwtException | IllegalArgumentException ex) {
            // Signature invalide, jeton expiré, malformé : on journalise sans détails sensibles.
            journal.debug("Jeton JWT invalide : {}", ex.getMessage());
            return false;
        }
    }

    /**
     * Extrait le username (sujet) d'un jeton préalablement validé.
     */
    public String extraireUsername(String token) {
        Claims claims = Jwts.parser().verifyWith(cle).build().parseSignedClaims(token).getPayload();
        return claims.getSubject();
    }

    public long getDureeValiditeMs() {
        return dureeValiditeMs;
    }
}
