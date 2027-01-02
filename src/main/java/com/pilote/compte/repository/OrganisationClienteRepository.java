package com.pilote.compte.repository;

import com.pilote.compte.model.OrganisationCliente;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Accès aux organisations clientes.
 */
@Repository
public interface OrganisationClienteRepository extends JpaRepository<OrganisationCliente, Long> {

    /** Permet d'éviter deux organisations portant exactement le même nom (insensible à la casse). */
    boolean existsByNomIgnoreCase(String nom);
}
