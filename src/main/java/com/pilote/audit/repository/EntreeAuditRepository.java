package com.pilote.audit.repository;

import com.pilote.audit.model.EntreeAudit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Accès en lecture au journal d'audit et en écriture réservée au service interne.
 *
 * <p>Aucun contrôleur n'expose de méthode save/delete : RG17 interdit toute
 * modification ou suppression d'une entrée du journal via l'API.</p>
 */
@Repository
public interface EntreeAuditRepository extends JpaRepository<EntreeAudit, Long> {

    /** Toutes les entrées en pagination (filtrées par le Pageable). */
    Page<EntreeAudit> findAll(Pageable pageable);

    /** Filtre par type d'objet (ex. PROJET). */
    Page<EntreeAudit> findByTypeObjet(String typeObjet, Pageable pageable);

    /** Filtre par identifiant d'objet (ex. PRJ-2027-001). */
    Page<EntreeAudit> findByIdObjet(String idObjet, Pageable pageable);

    /** Filtre combiné typeObjet + idObjet demandé par GET /audit. */
    Page<EntreeAudit> findByTypeObjetAndIdObjet(String typeObjet, String idObjet, Pageable pageable);
}
