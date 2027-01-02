package com.pilote.commun.exception;

import org.springframework.http.HttpStatus;

/**
 * Ressource absente de la base : traduite en HTTP 404 par le gestionnaire global.
 * Exemple : GET /api/v1/projets/PRJ-2027-999 ou un matricule inconnu.
 */
public class RessourceIntrouvableException extends ErreurMetierException {

    public RessourceIntrouvableException(String detail) {
        // Aucune règle RG associée à une simple ressource inexistante.
        super(HttpStatus.NOT_FOUND, detail, null, "ressource-introuvable");
    }
}
