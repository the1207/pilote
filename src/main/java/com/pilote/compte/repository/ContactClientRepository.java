package com.pilote.compte.repository;

import com.pilote.compte.model.ContactClient;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Accès aux contacts clients, notamment par organisation (RG14).
 */
@Repository
public interface ContactClientRepository extends JpaRepository<ContactClient, Long> {

    /** Liste paginée des contacts d'une organisation cliente. */
    Page<ContactClient> findByOrganisationId(Long organisationId, Pageable pageable);
}
