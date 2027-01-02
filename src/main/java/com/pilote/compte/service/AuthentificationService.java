package com.pilote.compte.service;

import com.pilote.compte.dto.ChangementMotDePasseRequest;
import com.pilote.compte.dto.LoginRequest;
import com.pilote.compte.dto.LoginResponse;
import com.pilote.compte.dto.ProfilResponse;
import com.pilote.compte.model.Collaborateur;
import com.pilote.compte.model.Utilisateur;
import com.pilote.compte.repository.UtilisateurRepository;
import com.pilote.commun.exception.NonAuthentifieException;
import com.pilote.securite.jwt.JwtUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service d'authentification et de gestion du profil connecté (S1).
 *
 * <p>Interactions :</p>
 * <ul>
 *   <li>{@link #connecter} lit l'utilisateur en base, vérifie le BCrypt, l'état
 *       actif puis délègue la création du JWT à JwtUtils ;</li>
 *   <li>{@link #changerMotDePasse} re-vérifie le mot de passe actuel, encode le
 *       nouveau en BCrypt et remet mustChangePassword à false (l'audit de la
 *       modification est automatique via AuditEntityListener) ;</li>
 *   <li>{@link #profil} construit le DTO attendu par GET /me.</li>
 * </ul>
 */
@Service
@Transactional
public class AuthentificationService {

    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;

    public AuthentificationService(UtilisateurRepository utilisateurRepository,
                                   PasswordEncoder passwordEncoder,
                                   JwtUtils jwtUtils) {
        this.utilisateurRepository = utilisateurRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtils = jwtUtils;
    }

    /**
     * Authentifie un utilisateur et délivre un JWT.
     *
     * @param requete username/password en clair
     * @return jeton, durée en secondes et indicateur de changement obligatoire
     * @throws NonAuthentifieException 401 si identifiants faux ou compte désactivé
     */
    public LoginResponse connecter(LoginRequest requete) {
        // 1. Recherche du compte ; message identique pour utilisateur inconnu ou mauvais mot de passe.
        Utilisateur utilisateur = utilisateurRepository.findByUsername(requete.username().trim())
                .orElseThrow(() -> new NonAuthentifieException("Nom d'utilisateur ou mot de passe incorrect"));

        // 2. Un compte désactivé ne peut plus se connecter (RG21 / contrat 401).
        if (!utilisateur.isActif()) {
            throw new NonAuthentifieException("Nom d'utilisateur ou mot de passe incorrect");
        }

        // 3. Comparaison du mot de passe fourni avec l'empreinte BCrypt stockée.
        if (!passwordEncoder.matches(requete.password(), utilisateur.getMotDePasseHache())) {
            throw new NonAuthentifieException("Nom d'utilisateur ou mot de passe incorrect");
        }

        // 4. Génération du jeton signé portant username + rôle global.
        String jeton = jwtUtils.generer(utilisateur.getUsername(), utilisateur.getRoleGlobal());

        // 5. expiresIn exprimé en secondes (durée max 1 h = 3600 s).
        long expiresInSecondes = jwtUtils.getDureeValiditeMs() / 1000;

        // 6. mustChangePassword indique à Angular d'afficher l'écran de changement obligatoire.
        return new LoginResponse(jeton, expiresInSecondes, utilisateur.isMustChangePassword());
    }

    /**
     * Change le mot de passe de l'utilisateur authentifié.
     *
     * @param username username issu du jeton (SecurityContext)
     * @param requete  mot de passe actuel + nouveau mot de passe déjà validé par Bean Validation
     * @throws NonAuthentifieException 401 si utilisateur absent/désactivé ou mot de passe actuel faux
     */
    public void changerMotDePasse(String username, ChangementMotDePasseRequest requete) {
        Utilisateur utilisateur = utilisateurRepository.findByUsername(username)
                .orElseThrow(() -> new NonAuthentifieException("Utilisateur non authentifié"));

        if (!utilisateur.isActif()) {
            throw new NonAuthentifieException("Compte désactivé");
        }

        // Vérification du mot de passe actuel : le client ne peut pas changer un mot de passe sans le connaître.
        if (!passwordEncoder.matches(requete.currentPassword(), utilisateur.getMotDePasseHache())) {
            throw new NonAuthentifieException("Le mot de passe actuel est incorrect");
        }

        // Nouveau mot de passe stocké uniquement sous forme d'empreinte BCrypt.
        utilisateur.setMotDePasseHache(passwordEncoder.encode(requete.newPassword()));
        // Le mot de passe provisoire a été changé : la contrainte tombe.
        utilisateur.setMustChangePassword(false);
        utilisateurRepository.save(utilisateur);
        // RG17 : l'écouteur d'audit JPA enregistre automatiquement la modification.
    }

    /**
     * Retourne le profil de l'utilisateur connecté (GET /api/v1/me).
     */
    @Transactional(readOnly = true)
    public ProfilResponse profil(String username) {
        Utilisateur utilisateur = utilisateurRepository.findByUsername(username)
                .orElseThrow(() -> new NonAuthentifieException("Utilisateur non authentifié"));
        // Le matricule n'existe que pour les collaborateurs (y compris un compte DIRECTION).
        String matricule = utilisateur instanceof Collaborateur c ? c.getMatricule() : null;
        return new ProfilResponse(
                utilisateur.getUsername(),
                utilisateur.getRoleGlobal(),
                matricule,
                utilisateur.getNomComplet()
        );
    }
}
