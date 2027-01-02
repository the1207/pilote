package com.pilote.commun.exception;

import org.springframework.http.HttpStatus;

/**
 * Authentification absente ou invalide (401).
 *
 * <p>Exemples : identifiants erronés à la connexion, compte désactivé, mot de passe
 * actuel incorrect lors du changement de mot de passe.</p>
 */
public class NonAuthentifieException extends ErreurMetierException {

    public NonAuthentifieException(String detail) {
        super(HttpStatus.UNAUTHORIZED, detail, null, "non-authentifie");
    }
}
