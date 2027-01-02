package com.pilote.compte.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Transmission du mot de passe provisoire d'un nouveau compte.
 *
 * <p>Conformément au cahier des charges (S1 / 2.4) : le mot de passe provisoire
 * est transmis par courriel ; en développement, il est affiché dans la console.
 * Ici l'implémentation de développement journalise les identifiants. Le module
 * notifications (module B) pourra remplacer cette méthode par un envoi asynchrone
 * via le serveur de courriel (Mailpit/MailHog) sans modifier les services appelants.</p>
 */
@Service
public class NotificationCompteService {

    private static final Logger journal = LoggerFactory.getLogger(NotificationCompteService.class);

    /**
     * Notifie la création d'un compte avec son mot de passe provisoire.
     *
     * @param email             destination du courriel
     * @param username          identifiant de connexion créé
     * @param motDePasseProvisoire mot de passe en clair (unique moment où il existe)
     */
    public void envoyerMotDePasseProvisoire(String email, String username, String motDePasseProvisoire) {
        // En développement : visible dans la console pour permettre la première connexion.
        journal.info("[DEV] Mot de passe provisoire du compte '{}' ({}) : {}",
                username, email, motDePasseProvisoire);
        // Production / module B : déclencher ici l'envoi de courriel asynchrone.
    }
}
