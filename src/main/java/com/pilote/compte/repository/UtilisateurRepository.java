package com.pilote.compte.repository;

import com.pilote.compte.model.Utilisateur;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Accès aux comptes utilisateurs (toutes sous-classes confondues).
 *
 * <p>Utilisé par la sécurité (chargement du UserDetails à chaque requête),
 * par l'authentification et pour vérifier l'unicité globale de username/email
 * entre collaborateurs et contacts clients.</p>
 */
@Repository
public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long> {

    /** Retrouve un compte par son identifiant de connexion (unique). */
    Optional<Utilisateur> findByUsername(String username);

    /** Vérifie qu'un username n'est pas déjà pris (collaborateurs et contacts confondus). */
    boolean existsByUsername(String username);

    /** Vérifie qu'un email n'est pas déjà utilisé (unicité globale, table utilisateurs). */
    boolean existsByEmail(String email);
}
