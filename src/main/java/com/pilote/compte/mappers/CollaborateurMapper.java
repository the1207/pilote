package com.pilote.compte.mappers;

import com.pilote.compte.dto.CollaborateurResponse;
import com.pilote.compte.model.Collaborateur;
import org.springframework.stereotype.Component;

/**
 * Mapper entité Collaborateur -> DTO CollaborateurResponse.
 * Le mot de passe haché n'est jamais copié dans le DTO.
 */
@Component
public class CollaborateurMapper {

    public CollaborateurResponse versReponse(Collaborateur collaborateur) {
        return new CollaborateurResponse(
                collaborateur.getId(),
                collaborateur.getMatricule(),
                collaborateur.getUsername(),
                collaborateur.getNom(),
                collaborateur.getPrenom(),
                collaborateur.getEmail(),
                collaborateur.getPoste(),
                collaborateur.getCapaciteHebdo(),
                collaborateur.isActif()
        );
    }
}
