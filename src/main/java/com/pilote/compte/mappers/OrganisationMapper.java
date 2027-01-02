package com.pilote.compte.mappers;

import com.pilote.compte.dto.ContactClientResponse;
import com.pilote.compte.dto.OrganisationResponse;
import com.pilote.compte.model.ContactClient;
import com.pilote.compte.model.OrganisationCliente;
import org.springframework.stereotype.Component;

/**
 * Mapper des organisations clientes et de leurs contacts.
 */
@Component
public class OrganisationMapper {

    public OrganisationResponse versReponse(OrganisationCliente organisation) {
        return new OrganisationResponse(
                organisation.getId(),
                organisation.getNom(),
                organisation.getSecteur()
        );
    }

    /**
     * Convertit un contact ; doit être appelé dans une transaction pour lire
     * getId() de l'organisation (proxy LAZY) sans LazyInitializationException.
     */
    public ContactClientResponse versReponseContact(ContactClient contact) {
        return new ContactClientResponse(
                contact.getId(),
                contact.getUsername(),
                contact.getNom(),
                contact.getPrenom(),
                contact.getEmail(),
                contact.getOrganisation() == null ? null : contact.getOrganisation().getId(),
                contact.isActif(),
                contact.isMustChangePassword()
        );
    }
}
