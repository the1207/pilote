package com.pilote.audit.serialisation;

import com.pilote.audit.service.AuditService;
import com.pilote.compte.model.Collaborateur;
import com.pilote.compte.model.ContactClient;
import com.pilote.compte.model.OrganisationCliente;
import com.pilote.compte.model.Utilisateur;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.lang.reflect.Method;
import java.util.Locale;

/**
 * Pont entre les écouteurs d'entités JPA (instanciés par Hibernate, pas par Spring)
 * et les beans Spring du module audit.
 *
 * <p>Rôle :</p>
 * <ul>
 *   <li>fournir le {@link AuditSerialiseur} et le {@link AuditService} ;</li>
 *   <li>déterminer le type et l'identifiant d'une entité auditée ;</li>
 *   <li>capturer le username de l'utilisateur authentifié ;</li>
 *   <li>différer l'écriture de l'entrée d'audit à {@code afterCommit} : ainsi une
 *       transaction métier annulée n'écrit aucun audit, et l'insertion d'audit ne
 *       perturbe pas le flush Hibernate en cours.</li>
 * </ul>
 */
@Component
public class AuditServiceLocator implements ApplicationContextAware {

    private static final Logger journal = LoggerFactory.getLogger(AuditServiceLocator.class);

    /** Contexte Spring injecté au démarrage, utilisé par les callbacks JPA statiques. */
    private static ApplicationContext contexte;

    @Override
    public void setApplicationContext(ApplicationContext applicationContext) {
        contexte = applicationContext;
    }

    /** Sérialise une entité via le bean AuditSerialiseur. */
    public static String serialiser(Object entite) {
        if (contexte == null) {
            return entite == null ? null : entite.toString();
        }
        return contexte.getBean(AuditSerialiseur.class).serialiser(entite);
    }

    /** Détermine le libellé typeObjet stocké dans le journal. */
    public static String typeObjet(Object entite) {
        if (entite instanceof Collaborateur) {
            return "COLLABORATEUR";
        }
        if (entite instanceof ContactClient) {
            return "CONTACT_CLIENT";
        }
        if (entite instanceof Utilisateur) {
            return "UTILISATEUR";
        }
        if (entite instanceof OrganisationCliente) {
            return "ORGANISATION";
        }
        // Fallback pour les entités des autres modules (Projet -> PROJET, Tache -> TACHE...).
        return entite.getClass().getSimpleName().toUpperCase(Locale.ROOT);
    }

    /**
     * Extrait l'identifiant de l'objet : priorité au code fonctionnel (getCode,
     * ex. PRJ-2027-001), sinon à l'id numérique, sinon au matricule.
     */
    public static String extraireIdentifiant(Object entite) {
        for (String nomMethode : new String[]{"getCode", "getId", "getMatricule"}) {
            try {
                Method methode = entite.getClass().getMethod(nomMethode);
                Object valeur = methode.invoke(entite);
                if (valeur != null) {
                    return String.valueOf(valeur);
                }
            } catch (Exception ignore) {
                // Méthode absente sur ce type d'entité : on essaie la suivante.
            }
        }
        return "?";
    }

    /** Username de l'utilisateur authentifié, ou null pour une opération système. */
    public static String auteurCourant() {
        Authentication authentification = SecurityContextHolder.getContext().getAuthentication();
        if (authentification == null || !authentification.isAuthenticated()) {
            return null;
        }
        String nom = authentification.getName();
        // Le filtre JWT ne pose jamais "anonymousUser" ; on l'écarte par sécurité.
        if (nom == null || "anonymousUser".equals(nom)) {
            return null;
        }
        return nom;
    }

    /**
     * Publie une entrée d'audit après commit de la transaction métier.
     * Si aucune synchronisation transactionnelle n'est active, écrit immédiatement.
     */
    public static void publierApresCommit(String typeObjet, String idObjet,
                                          String ancienneValeur, String nouvelleValeur) {
        if (contexte == null) {
            return;
        }
        String auteur = auteurCourant();
        Runnable ecriture = () -> {
            try {
                // Bean proxy Spring : la propagation REQUIRES_NEW s'applique bien.
                contexte.getBean(AuditService.class).enregistrer(
                        typeObjet, idObjet, ancienneValeur, nouvelleValeur, auteur);
            } catch (Exception ex) {
                // Une panne du journal ne doit pas faire échouer l'opération métier déjà validée.
                journal.error("Échec d'écriture du journal d'audit pour {} {}", typeObjet, idObjet, ex);
            }
        };

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    ecriture.run();
                }
            });
        } else {
            ecriture.run();
        }
    }
}
