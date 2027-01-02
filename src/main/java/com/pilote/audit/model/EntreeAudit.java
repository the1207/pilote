package com.pilote.audit.model;

import com.pilote.compte.model.Utilisateur;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Entrée du journal d'audit (RG17).
 *
 * <p>Chaque création, modification (y compris un changement d'état) ou suppression
 * d'une entité auditée produit une ligne contenant : l'auteur, la date et l'heure,
 * le type et l'identifiant de l'objet, l'ancienne et la nouvelle valeur.</p>
 *
 * <p>Sécurité : cette entité n'est jamais modifiable ni supprimable via l'API.
 * Elle n'a pas d'écouteur d'audit (sinon une entrée d'audit en auditerait une autre).
 * Seul le service d'audit interne crée des instances ; l'API ne propose que GET.</p>
 */
@Entity
@Table(name = "entrees_audit")
public class EntreeAudit {

    /** Identifiant technique de l'entrée d'audit. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Horodatage exact de l'écriture dans le journal (Instant UTC). */
    @Column(name = "date_heure", nullable = false)
    private Instant dateHeure;

    /** Type de l'objet audité : PROJET, TACHE, COLLABORATEUR, ORGANISATION... */
    @Column(name = "type_objet", nullable = false, length = 100)
    private String typeObjet;

    /** Identifiant de l'objet audité : code projet PRJ-2027-001 ou id numérique. */
    @Column(name = "id_objet", nullable = false, length = 100)
    private String idObjet;

    /** Photographie JSON de l'objet avant l'opération (null pour une création). */
    @Column(name = "ancienne_valeur", columnDefinition = "TEXT")
    private String ancienneValeur;

    /** Photographie JSON de l'objet après l'opération (null pour une suppression). */
    @Column(name = "nouvelle_valeur", columnDefinition = "TEXT")
    private String nouvelleValeur;

    /**
     * Auteur authentifié de l'opération. Nullable car les opérations systèmes
     * (initialisation des données de démonstration, tâches planifiées) n'ont pas
     * d'utilisateur connecté.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "auteur_id")
    private Utilisateur auteur;

    /** Constructeur requis par JPA. */
    protected EntreeAudit() {
    }

    /**
     * Fabrique une entrée d'audit horodatée. Utilisée uniquement par AuditService.
     *
     * @param typeObjet       type de l'objet
     * @param idObjet         identifiant de l'objet
     * @param ancienneValeur  valeur avant (null si création)
     * @param nouvelleValeur  valeur après (null si suppression)
     * @param auteur          utilisateur à l'origine de l'action (peut être null)
     */
    public static EntreeAudit creer(String typeObjet, String idObjet,
                                    String ancienneValeur, String nouvelleValeur,
                                    Utilisateur auteur) {
        EntreeAudit entree = new EntreeAudit();
        entree.dateHeure = Instant.now();
        entree.typeObjet = typeObjet;
        entree.idObjet = idObjet;
        entree.ancienneValeur = ancienneValeur;
        entree.nouvelleValeur = nouvelleValeur;
        entree.auteur = auteur;
        return entree;
    }

    // Pas de mutateurs publics : le journal est en écriture seule côté métier.

    public Long getId() {
        return id;
    }

    public Instant getDateHeure() {
        return dateHeure;
    }

    public String getTypeObjet() {
        return typeObjet;
    }

    public String getIdObjet() {
        return idObjet;
    }

    public String getAncienneValeur() {
        return ancienneValeur;
    }

    public String getNouvelleValeur() {
        return nouvelleValeur;
    }

    public Utilisateur getAuteur() {
        return auteur;
    }
}
