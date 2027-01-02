package com.pilote.compte.repository;

import com.pilote.compte.model.Collaborateur;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

/**
 * Accès aux collaborateurs (table fille de l'héritage JOINED).
 */
@Repository
public interface CollaborateurRepository extends JpaRepository<Collaborateur, Long> {

    /** Retrouve un collaborateur par son matricule (clé fonctionnelle des routes). */
    Optional<Collaborateur> findByMatricule(String matricule);

    /** Vérifie l'unicité d'un matricule avant création ou modification. */
    boolean existsByMatricule(String matricule);

    /** Liste paginée filtrée par état actif (GET /collaborateurs?actif=true). */
    Page<Collaborateur> findByActif(boolean actif, Pageable pageable);
}
