package com.pilote.audit.mapper;

import com.pilote.audit.dto.EntreeAuditResponse;
import com.pilote.audit.model.EntreeAudit;
import com.pilote.compte.model.Utilisateur;
import org.springframework.stereotype.Component;

/**
 * Convertit une entité EntreeAudit en DTO de réponse.
 *
 * <p>Ce mapper est appelé à l'intérieur d'une transaction en lecture (AuditService)
 * afin de pouvoir lire {@code auteur.getNomComplet()} sans LazyInitializationException.</p>
 */
@Component
public class AuditMapper {

    public EntreeAuditResponse versReponse(EntreeAudit entree) {
        Utilisateur auteur = entree.getAuteur();
        return new EntreeAuditResponse(
                entree.getId(),
                entree.getDateHeure(),
                entree.getTypeObjet(),
                entree.getIdObjet(),
                entree.getAncienneValeur(),
                entree.getNouvelleValeur(),
                // On ne renvoie que des informations non sensibles sur l'auteur.
                auteur == null ? null : auteur.getUsername(),
                auteur == null ? null : auteur.getNomComplet()
        );
    }
}
