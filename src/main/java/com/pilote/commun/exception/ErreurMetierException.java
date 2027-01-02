package com.pilote.commun.exception;

import org.springframework.http.HttpStatus;

/**
 * Exception racine des erreurs métier de PILOTE.
 *
 * <p>Elle porte les informations nécessaires au format Problem Details (RFC 9457) :
 * le code HTTP, un détail lisible par l'utilisateur, la règle de gestion éventuelle
 * (RG01 à RG21) et un type d'erreur qui devient la fin de l'URI {@code type}.</p>
 *
 * <p>Interaction : cette exception est levée par les services métier, remonte au
 * contrôleur (non interceptée) puis est traduite en {@code application/problem+json}
 * par {@link com.pilote.commun.api.GestionnaireErreurs}.</p>
 */
public class ErreurMetierException extends RuntimeException {

    /** Code HTTP qui sera renvoyé au client (400, 401, 403, 404, 409, 422...). */
    private final HttpStatus statut;

    /** Numéro de la règle de gestion violée (RG02, RG05...), null si sans objet. */
    private final String regle;

    /** Dernier segment de l'URI "type" du Problem Details (ex. regle-metier). */
    private final String typeErreur;

    /**
     * @param statut      code HTTP à renvoyer
     * @param detail      message explicatif affiché par Angular
     * @param regle       numéro de règle RG ou null
     * @param typeErreur  identifiant du type Problem Details
     */
    public ErreurMetierException(HttpStatus statut, String detail, String regle, String typeErreur) {
        // Le message de RuntimeException sert aussi de "detail" Problem Details.
        super(detail);
        this.statut = statut;
        this.regle = regle;
        this.typeErreur = typeErreur;
    }

    /**
     * Raccourci pour une violation de règle de gestion : réponse 422 (RG03, RG05...).
     *
     * @param detail message précis pour l'utilisateur
     * @param regle  numéro de la règle violée (ex. "RG03")
     * @return exception prête à être levée
     */
    public static ErreurMetierException regleMetier(String detail, String regle) {
        return new ErreurMetierException(HttpStatus.UNPROCESSABLE_ENTITY, detail, regle, "regle-metier");
    }

    /**
     * Raccourci pour un conflit d'état ou d'unicité : réponse 409 (RG06, RG08, RG21...).
     *
     * @param detail message précis pour l'utilisateur
     * @param regle  numéro de règle ou null
     * @return exception prête à être levée
     */
    public static ErreurMetierException conflit(String detail, String regle) {
        return new ErreurMetierException(HttpStatus.CONFLICT, detail, regle, "conflit");
    }

    public HttpStatus getStatut() {
        return statut;
    }

    public String getRegle() {
        return regle;
    }

    public String getTypeErreur() {
        return typeErreur;
    }
}
