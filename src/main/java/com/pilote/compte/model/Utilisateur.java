package com.pilote.compte.model;

import com.pilote.audit.listener.AuditEntityListener;
import com.pilote.compte.enums.RoleGlobal;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.DiscriminatorType;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.Table;

/**
 * Compte utilisateur de PILOTE — classe abstraite racine de l'héritage JPA.
 *
 * <p>Stratégie d'héritage choisie : {@link InheritanceType#JOINED}.
 * Les colonnes communes (identifiants, mot de passe, rôle global, état du compte)
 * sont dans la table {@code utilisateurs} ; les colonnes propres aux collaborateurs
 * (matricule, poste, capacité hebdomadaire) et aux contacts clients (organisation)
 * sont dans leurs tables respectives reliées par une clé étrangère partageant
 * l'identifiant. Ce choix évite les colonnes nullables d'une table unique et
 * correspond au diagramme de classes (Utilisateur « abstract »).</p>
 *
 * <p>RG17 : l'écouteur {@link AuditEntityListener} enregistre automatiquement
 * toute création, modification (dont un changement d'état comme la désactivation)
 * et suppression dans le journal d'audit. Aucun appel manuel n'est nécessaire.</p>
 */
@Entity
@Table(name = "utilisateurs")
@Inheritance(strategy = InheritanceType.JOINED)
@DiscriminatorColumn(name = "type_utilisateur", discriminatorType = DiscriminatorType.STRING, length = 31)
@EntityListeners(AuditEntityListener.class)
public abstract class Utilisateur {

    /** Identifiant technique généré par la base (AUTO_INCREMENT). */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identifiant de connexion unique saisi dans POST /auth/login. */
    @Column(name = "username", nullable = false, unique = true, length = 100)
    private String username;

    /** Adresse électronique unique du compte. */
    @Column(name = "email", nullable = false, unique = true, length = 255)
    private String email;

    /** Empreinte BCrypt du mot de passe : le mot de passe en clair n'est jamais stocké. */
    @Column(name = "mot_de_passe_hache", nullable = false, length = 255)
    private String motDePasseHache;

    /** Nom de famille. */
    @Column(name = "nom", nullable = false, length = 100)
    private String nom;

    /** Prénom. */
    @Column(name = "prenom", nullable = false, length = 100)
    private String prenom;

    /** Rôle global porté par le compte et recopié dans le JWT à la connexion. */
    @Enumerated(EnumType.STRING)
    @Column(name = "role_global", nullable = false, length = 30)
    private RoleGlobal roleGlobal;

    /**
     * Compte actif. RG21 : un collaborateur qui quitte l'entreprise est désactivé
     * (actif = false) et jamais supprimé physiquement. Un compte désactivé ne peut
     * plus se connecter et ses jetons encore valides sont refusés par le filtre JWT.
     */
    @Column(name = "actif", nullable = false)
    private boolean actif = true;

    /**
     * Vrai tant que le mot de passe provisoire n'a pas été changé.
     * La connexion renvoie mustChangePassword=true et Angular force l'écran de
     * changement de mot de passe. Le service de changement remet ce drapeau à false.
     */
    @Column(name = "must_change_password", nullable = false)
    private boolean mustChangePassword = true;

    /** Constructeur sans argument requis par JPA (accès via réflexion). */
    protected Utilisateur() {
    }

    /**
     * Constructeur pratique utilisé par les sous-classes et les services.
     *
     * @param username identifiant de connexion
     * @param email    adresse électronique
     * @param nom      nom de famille
     * @param prenom   prénom
     * @param role     rôle global du compte
     */
    protected Utilisateur(String username, String email, String nom, String prenom, RoleGlobal role) {
        this.username = username;
        this.email = email;
        this.nom = nom;
        this.prenom = prenom;
        this.roleGlobal = role;
        // Par défaut un compte est actif et doit changer son mot de passe provisoire.
        this.actif = true;
        this.mustChangePassword = true;
    }

    // ---------------------------------------------------------------------
    // Accesseurs et mutateurs : l'entité n'est jamais exposée par l'API,
    // seuls les services et les mappers DTO les utilisent.
    // ---------------------------------------------------------------------

    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getMotDePasseHache() {
        return motDePasseHache;
    }

    public void setMotDePasseHache(String motDePasseHache) {
        this.motDePasseHache = motDePasseHache;
    }

    public String getNom() {
        return nom;
    }

    public void setNom(String nom) {
        this.nom = nom;
    }

    public String getPrenom() {
        return prenom;
    }

    public void setPrenom(String prenom) {
        this.prenom = prenom;
    }

    public RoleGlobal getRoleGlobal() {
        return roleGlobal;
    }

    public void setRoleGlobal(RoleGlobal roleGlobal) {
        this.roleGlobal = roleGlobal;
    }

    public boolean isActif() {
        return actif;
    }

    public void setActif(boolean actif) {
        this.actif = actif;
    }

    public boolean isMustChangePassword() {
        return mustChangePassword;
    }

    public void setMustChangePassword(boolean mustChangePassword) {
        this.mustChangePassword = mustChangePassword;
    }

    /**
     * Nom complet prêt à afficher dans GET /me et les réponses d'audit.
     */
    public String getNomComplet() {
        return prenom + " " + nom;
    }
}
