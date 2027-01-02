package com.pilote.commun.exception;

import org.springframework.http.HttpStatus;

/**
 * Conflit métier ou contrainte d'unicité (409).
 *
 * <p>Utilisée par exemple quand un matricule ou un email existe déjà lors de la
 * création d'un collaborateur, ou pour un conflit de version optimiste.</p>
 */
public class ConflitException extends ErreurMetierException {

    public ConflitException(String detail, String regle) {
        super(HttpStatus.CONFLICT, detail, regle, "conflit");
    }

    public ConflitException(String detail) {
        this(detail, null);
    }
}
