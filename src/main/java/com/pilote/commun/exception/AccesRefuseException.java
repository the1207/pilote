package com.pilote.commun.exception;

import org.springframework.http.HttpStatus;

/**
 * Accès interdit à une ressource (403).
 *
 * <p>Utilisée quand un utilisateur authentifié n'a pas le rôle global ou le rôle
 * projet nécessaire, par exemple un collaborateur qui appelle une route DIRECTION
 * ou un contact client qui vise le projet d'une autre organisation (RG14).</p>
 */
public class AccesRefuseException extends ErreurMetierException {

    public AccesRefuseException(String detail) {
        super(HttpStatus.FORBIDDEN, detail, null, "acces-refuse");
    }

    public AccesRefuseException(String detail, String regle) {
        super(HttpStatus.FORBIDDEN, detail, regle, "acces-refuse");
    }
}
