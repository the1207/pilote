package com.pilote.compte.model;

import com.pilote.compte.enums.RoleGlobal;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * Collaborateur de NUMERIA (sous-classe concrète de {@link Utilisateur}).
 *
 * <p>Table {@code collaborateurs} liée à {@code utilisateurs} par son identifiant
 * (stratégie JOINED). Un membre de la direction est également stocké dans cette
 * table (rôle global DIRECTION, matricule D001 dans les données de démonstration),
 * ce qui lui donne un matricule dans GET /me. Les collaborateurs créés par
 * POST /api/v1/collaborateurs ont, eux, le rôle global COLLABORATEUR.</p>
 *
 * <p>RG21 : la sortie d'un collaborateur se traduit par {@code actif = false},
 * jamais par une suppression physique.</p>
 */
@Entity
@Table(name = "collaborateurs")
@DiscriminatorValue("COLLABORATEUR")
public class Collaborateur extends Utilisateur {

    /** Matricule unique du collaborateur (ex. C001), utilisé dans de nombreuses routes. */
    @Column(name = "matricule", nullable = false, unique = true, length = 50)
    private String matricule;

    /** Poste occupé (ex. développeur, designer). */
    @Column(name = "poste", length = 150)
    private String poste;

    /**
     * Capacité hebdomadaire en heures (40 h par défaut).
     * RG11 : sert à détecter la surcharge d'un collaborateur sur une semaine.
     */
    @Column(name = "capacite_hebdo", nullable = false)
    private int capaciteHebdo = 40;

    /** Constructeur requis par JPA. */
    protected Collaborateur() {
    }

    /**
     * Crée un collaborateur actif avec mot de passe provisoire.
     *
     * @param username identifiant de connexion
     * @param email    adresse électronique
     * @param nom      nom de famille
     * @param prenom   prénom
     * @param role     rôle global (COLLABORATEUR ou DIRECTION)
     * @param matricule matricule unique
     * @param poste    poste occupé
     * @param capaciteHebdo capacité hebdomadaire en heures
     */
    public Collaborateur(String username, String email, String nom, String prenom, RoleGlobal role,
                         String matricule, String poste, int capaciteHebdo) {
        // Appelle le constructeur de Utilisateur : actif=true, mustChangePassword=true.
        super(username, email, nom, prenom, role);
        this.matricule = matricule;
        this.poste = poste;
        this.capaciteHebdo = capaciteHebdo;
    }

    public String getMatricule() {
        return matricule;
    }

    public void setMatricule(String matricule) {
        this.matricule = matricule;
    }

    public String getPoste() {
        return poste;
    }

    public void setPoste(String poste) {
        this.poste = poste;
    }

    public int getCapaciteHebdo() {
        return capaciteHebdo;
    }

    public void setCapaciteHebdo(int capaciteHebdo) {
        this.capaciteHebdo = capaciteHebdo;
    }
}
