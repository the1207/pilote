package com.pilote.commun.api;

import com.pilote.commun.exception.ErreurMetierException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Gestionnaire global des erreurs de l'API (RG : format Problem Details RFC 9457).
 *
 * <p>Interaction : toutes les exceptions non traitées par un contrôleur arrivent ici.
 * Le gestionnaire construit un {@link ProblemDetail} avec {@code type}, {@code title},
 * {@code status}, {@code detail}, {@code instance} et, si applicable, {@code regle}
 * ou {@code erreurs}. Aucune stack trace n'est jamais renvoyée au client.</p>
 */
@RestControllerAdvice
public class GestionnaireErreurs {

    private static final Logger journal = LoggerFactory.getLogger(GestionnaireErreurs.class);
    private static final String BASE_TYPE = "https://pilote.numeria.tg/erreurs/";

    /**
     * Traduit une ErreurMetierException (et ses sous-classes 401/403/404/409/422)
     * en Problem Details en conservant le code HTTP et la règle RG éventuelle.
     */
    @ExceptionHandler(ErreurMetierException.class)
    public ResponseEntity<ProblemDetail> gererErreurMetier(ErreurMetierException ex,
                                                           HttpServletRequest requete) {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(ex.getStatut(), ex.getMessage());
        probleme.setType(URI.create(BASE_TYPE + ex.getTypeErreur()));
        probleme.setTitle(titreSelonStatut(ex.getStatut()));
        probleme.setInstance(URI.create(requete.getRequestURI()));
        if (ex.getRegle() != null) {
            // Propriété supplémentaire exigée par le cahier des charges : "regle": "RG05".
            probleme.setProperty("regle", ex.getRegle());
        }
        return ResponseEntity.status(ex.getStatut()).body(probleme);
    }

    /**
     * Erreurs de validation Bean Validation sur un corps de requête (@Valid).
     * Retourne 400 avec la propriété "erreurs" : champ -> message.
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> gererValidationCorps(MethodArgumentNotValidException ex,
                                                              HttpServletRequest requete) {
        Map<String, String> erreurs = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(erreur ->
                // On garde le premier message par champ pour une réponse stable.
                erreurs.putIfAbsent(erreur.getField(), erreur.getDefaultMessage()));
        return construireErreurValidation("Un ou plusieurs champs sont invalides", erreurs, requete);
    }

    /**
     * Erreurs de validation sur les paramètres de méthode (path variables,
     * request params) avec Spring 6.1+ / Spring Boot 4.
     */
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ProblemDetail> gererValidationParametres(HandlerMethodValidationException ex,
                                                                   HttpServletRequest requete) {
        Map<String, String> erreurs = new LinkedHashMap<>();
        ex.getParameterValidationResults().forEach(resultat -> {
            String nom = resultat.getMethodParameter().getParameterName();
            resultat.getResolvableErrors().forEach(erreur ->
                    erreurs.putIfAbsent(nom == null ? "parametre" : nom, erreur.getDefaultMessage()));
        });
        return construireErreurValidation("Un ou plusieurs paramètres sont invalides", erreurs, requete);
    }

    /**
     * Violations de contraintes sur des beans validés manuellement (@Validated).
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ProblemDetail> gererContrainte(ConstraintViolationException ex,
                                                         HttpServletRequest requete) {
        Map<String, String> erreurs = new LinkedHashMap<>();
        ex.getConstraintViolations().forEach(violation -> {
            String chemin = violation.getPropertyPath().toString();
            String champ = chemin.contains(".") ? chemin.substring(chemin.lastIndexOf('.') + 1) : chemin;
            erreurs.putIfAbsent(champ, violation.getMessage());
        });
        return construireErreurValidation("Des contraintes de validation ne sont pas respectées",
                erreurs, requete);
    }

    /**
     * Corps JSON illisible ou mal formé, ou type de paramètre incorrect.
     */
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ProblemDetail> gererRequeteMalFormee(Exception ex, HttpServletRequest requete) {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST, "Le corps de la requête ou un paramètre est mal formé");
        probleme.setType(URI.create(BASE_TYPE + "requete-invalide"));
        probleme.setTitle("Requête invalide");
        probleme.setInstance(URI.create(requete.getRequestURI()));
        return ResponseEntity.badRequest().body(probleme);
    }

    /**
     * Refus de méthode (@PreAuthorize) ou règle d'accès -> 403 Problem Details.
     */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ProblemDetail> gererAccesRefuse(AccessDeniedException ex,
                                                          HttpServletRequest requete) {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(
                HttpStatus.FORBIDDEN, "Vous n'avez pas les droits nécessaires pour cette opération");
        probleme.setType(URI.create(BASE_TYPE + "acces-refuse"));
        probleme.setTitle("Accès refusé");
        probleme.setInstance(URI.create(requete.getRequestURI()));
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(probleme);
    }

    /**
     * Exception d'authentification remontée jusqu'au contrôleur -> 401 Problem Details.
     */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ProblemDetail> gererAuthentification(AuthenticationException ex,
                                                               HttpServletRequest requete) {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(
                HttpStatus.UNAUTHORIZED, "Authentification requise");
        probleme.setType(URI.create(BASE_TYPE + "non-authentifie"));
        probleme.setTitle("Authentification requise");
        probleme.setInstance(URI.create(requete.getRequestURI()));
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(probleme);
    }

    /**
     * Filet de sécurité pour les contraintes SQL (unicité) non vérifiées avant concurrence.
     * Le message SQL interne n'est jamais exposé.
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ProblemDetail> gererIntegrite(DataIntegrityViolationException ex,
                                                        HttpServletRequest requete) {
        journal.warn("Violation d'intégrité en base : {}", ex.getMostSpecificCause().getMessage());
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT, "La ressource est en conflit avec une donnée existante");
        probleme.setType(URI.create(BASE_TYPE + "conflit"));
        probleme.setTitle("Conflit");
        probleme.setInstance(URI.create(requete.getRequestURI()));
        return ResponseEntity.status(HttpStatus.CONFLICT).body(probleme);
    }

    /**
     * Erreur imprévue : journalisée côté serveur, réponse 500 sans stack trace.
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> gererErreurInterne(Exception ex, HttpServletRequest requete) {
        journal.error("Erreur interne non gérée sur {} {}", requete.getMethod(), requete.getRequestURI(), ex);
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(
                HttpStatus.INTERNAL_SERVER_ERROR, "Une erreur interne est survenue");
        probleme.setType(URI.create(BASE_TYPE + "erreur-interne"));
        probleme.setTitle("Erreur interne");
        probleme.setInstance(URI.create(requete.getRequestURI()));
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(probleme);
    }

    /**
     * Construit un Problem Detail 400 avec la carte des champs en faute.
     */
    private ResponseEntity<ProblemDetail> construireErreurValidation(String detail,
                                                                      Map<String, String> erreurs,
                                                                      HttpServletRequest requete) {
        ProblemDetail probleme = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detail);
        probleme.setType(URI.create(BASE_TYPE + "validation"));
        probleme.setTitle("Erreur de validation");
        probleme.setInstance(URI.create(requete.getRequestURI()));
        // Propriété "erreurs" demandée par le cahier des charges pour les 400.
        probleme.setProperty("erreurs", erreurs);
        return ResponseEntity.badRequest().body(probleme);
    }

    /**
     * Titre lisible associé au statut HTTP.
     */
    private String titreSelonStatut(HttpStatus statut) {
        return switch (statut) {
            case UNPROCESSABLE_ENTITY -> "Règle de gestion non respectée";
            case CONFLICT -> "Conflit";
            case FORBIDDEN -> "Accès refusé";
            case UNAUTHORIZED -> "Authentification requise";
            case NOT_FOUND -> "Ressource introuvable";
            case BAD_REQUEST -> "Requête invalide";
            default -> "Erreur métier";
        };
    }
}
