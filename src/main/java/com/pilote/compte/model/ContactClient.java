package com.pilote.compte.model;

import com.pilote.compte.enums.RoleGlobal;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Contact d'une organisation cliente (sous-classe concrète de {@link Utilisateur}).
 *
 * <p>Un contact possède un compte de connexion (rôle global CLIENT) créé par la
 * direction avec un mot de passe provisoire. La relation ManyToOne vers son
 * organisation est chargée paresseusement ; les DTO ne l'exposent que par son
 * identifiant pour éviter les problèmes de sérialisation et les requêtes N+1.</p>
 *
 * <p>RG14 : le contrôle d'accès des projets et documents utilisera l'organisation
 * de ce contact. RG15 : seul un contact de l'organisation du projet valide ou
 * refuse un livrable partagé.</p>
 */
@Entity
@Table(name = "contacts_clients")
@DiscriminatorValue("CLIENT")
public class ContactClient extends Utilisateur {

    /**
     * Organisation cliente du contact. Le rattachement est obligatoire : un contact
     * sans organisation ne pourrait voir aucun projet (RG14).
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organisation_id", nullable = false)
    private OrganisationCliente organisation;

    /** Constructeur requis par JPA. */
    protected ContactClient() {
    }

    /**
     * Crée un contact client associé à une organisation.
     *
     * @param username identifiant de connexion choisi par la direction
     * @param email    adresse électronique
     * @param nom      nom
     * @param prenom   prénom
     * @param organisation organisation cliente de rattachement
     */
    public ContactClient(String username, String email, String nom, String prenom,
                         OrganisationCliente organisation) {
        // Le rôle global d'un contact est toujours CLIENT.
        super(username, email, nom, prenom, RoleGlobal.CLIENT);
        this.organisation = organisation;
    }

    public OrganisationCliente getOrganisation() {
        return organisation;
    }

    public void setOrganisation(OrganisationCliente organisation) {
        this.organisation = organisation;
    }
}
