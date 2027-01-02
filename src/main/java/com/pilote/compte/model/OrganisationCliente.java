package com.pilote.compte.model;

import com.pilote.audit.listener.AuditEntityListener;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Organisation cliente de NUMERIA (ex. Commune de Tsévié, Mairie de Kara).
 *
 * <p>RG14 : un contact client ne voit que les projets de son organisation.
 * La relation vers les contacts est portée par {@link ContactClient} (ManyToOne)
 * pour éviter une collection bidirectionnelle paresseuse et les cycles JSON.</p>
 *
 * <p>RG17 : la création est auditée automatiquement par {@link AuditEntityListener}.</p>
 */
@Entity
@Table(name = "organisations_clientes")
@EntityListeners(AuditEntityListener.class)
public class OrganisationCliente {

    /** Identifiant technique généré par la base. */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Raison sociale ou nom de l'organisation. */
    @Column(name = "nom", nullable = false, length = 200)
    private String nom;

    /** Secteur d'activité (ex. administration publique). */
    @Column(name = "secteur", length = 150)
    private String secteur;

    /** Constructeur requis par JPA. */
    protected OrganisationCliente() {
    }

    public OrganisationCliente(String nom, String secteur) {
        this.nom = nom;
        this.secteur = secteur;
    }

    public Long getId() {
        return id;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getSecteur() {
        return secteur;
    }

    public void setSecteur(String secteur) {
        this.secteur = secteur;
    }
}
