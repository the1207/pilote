package com.pilote.audit.listener;

import com.pilote.audit.serialisation.AuditServiceLocator;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.PostRemove;
import jakarta.persistence.PostUpdate;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Écouteur d'entités JPA transversal réalisant RG17.
 *
 * <p>Mécanisme : chaque entité auditée est annotée {@code @EntityListeners}.
 * Hibernate appelle automatiquement ces méthodes à chaque cycle de vie, sans
 * aucun appel copié dans les services :</p>
 * <ul>
 *   <li>{@link #apresChargement} mémorise la photographie de l'état chargé
 *       (ancienne valeur) dans une carte faible liée à l'instance ;</li>
 *   <li>{@link #apresCreation} publie une entrée CREATION (ancienne = null) ;</li>
 *   <li>{@link #apresModification} publie MODIFICATION (ancienne + nouvelle) ;</li>
 *   <li>{@link #apresSuppression} publie SUPPRESSION (ancienne + nouvelle = null).</li>
 * </ul>
 *
 * <p>Les entrées sont écrites après commit par {@link AuditServiceLocator}.
 * La carte utilise des clés faibles pour ne pas retenir les entités en mémoire.</p>
 */
public class AuditEntityListener {

    /** Instantanés des entités chargées, associés par identité d'instance (clés faibles). */
    private static final Map<Object, String> INSTANTANES =
            Collections.synchronizedMap(new WeakHashMap<>());

    /** Mémorise l'état initial d'une entité chargée depuis la base. */
    @PostLoad
    public void apresChargement(Object entite) {
        INSTANTANES.put(entite, AuditServiceLocator.serialiser(entite));
    }

    /** Trace la création d'une entité (id généré disponible après insertion). */
    @PostPersist
    public void apresCreation(Object entite) {
        String nouvelleValeur = AuditServiceLocator.serialiser(entite);
        // Conserve la nouvelle valeur pour une éventuelle modification dans la même transaction.
        INSTANTANES.put(entite, nouvelleValeur);
        AuditServiceLocator.publierApresCommit(
                AuditServiceLocator.typeObjet(entite),
                AuditServiceLocator.extraireIdentifiant(entite),
                null,
                nouvelleValeur);
    }

    /** Trace la modification d'une entité (y compris un changement d'état/désactivation). */
    @PostUpdate
    public void apresModification(Object entite) {
        String nouvelleValeur = AuditServiceLocator.serialiser(entite);
        String ancienneValeur = INSTANTANES.put(entite, nouvelleValeur);
        if (ancienneValeur == null) {
            // Cas rare : entité mise à jour sans PostLoad (ex. persist + flush) : ancienne inconnue.
            ancienneValeur = null;
        }
        AuditServiceLocator.publierApresCommit(
                AuditServiceLocator.typeObjet(entite),
                AuditServiceLocator.extraireIdentifiant(entite),
                ancienneValeur,
                nouvelleValeur);
    }

    /** Trace la suppression d'une entité (interdite sauf projet BROUILLON, RG21). */
    @PostRemove
    public void apresSuppression(Object entite) {
        String ancienneValeur = INSTANTANES.remove(entite);
        if (ancienneValeur == null) {
            ancienneValeur = AuditServiceLocator.serialiser(entite);
        }
        AuditServiceLocator.publierApresCommit(
                AuditServiceLocator.typeObjet(entite),
                AuditServiceLocator.extraireIdentifiant(entite),
                ancienneValeur,
                null);
    }
}
