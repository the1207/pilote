package com.pilote.audit.dto;

import java.time.Instant;

/**
 * DTO de sortie d'une entrée d'audit.
 * L'entité JPA n'est jamais exposée : le contrôleur renvoie uniquement ce record.
 *
 * @param id               identifiant de l'entrée
 * @param dateHeure        date et heure de l'opération
 * @param typeObjet        type de l'objet audité
 * @param idObjet          identifiant de l'objet
 * @param ancienneValeur   valeur avant l'opération (null si création)
 * @param nouvelleValeur   valeur après l'opération (null si suppression)
 * @param auteurUsername   username de l'auteur (null si opération système)
 * @param auteurNomComplet nom complet de l'auteur (null si opération système)
 */
public record EntreeAuditResponse(
        Long id,
        Instant dateHeure,
        String typeObjet,
        String idObjet,
        String ancienneValeur,
        String nouvelleValeur,
        String auteurUsername,
        String auteurNomComplet
) {
}
