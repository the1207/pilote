package com.pilote.securite;

import com.pilote.compte.model.Utilisateur;
import com.pilote.compte.repository.UtilisateurRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service Spring Security qui charge un compte par son username.
 *
 * <p>Appelé à chaque requête par AuthTokenFilter et à la connexion. Il relit
 * toujours la base : un rôle modifié ou une désactivation sont donc pris en
 * compte immédiatement, sans attendre l'expiration du JWT.</p>
 */
@Service
@Transactional(readOnly = true)
public class UtilisateurDetailsService implements UserDetailsService {

    private final UtilisateurRepository utilisateurRepository;

    public UtilisateurDetailsService(UtilisateurRepository utilisateurRepository) {
        this.utilisateurRepository = utilisateurRepository;
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        Utilisateur utilisateur = utilisateurRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Utilisateur introuvable : " + username));
        // Retourne l'adaptateur : l'état actif est évalué par le filtre/authentification.
        return UserDetailsImpl.construire(utilisateur);
    }
}
