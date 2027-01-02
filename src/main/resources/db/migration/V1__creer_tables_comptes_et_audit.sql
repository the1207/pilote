-- =============================================================================
-- V1 : tables du module comptes, sécurité, clients et audit (RG17 / RG21).
-- Ce fichier est la source de vérité du schéma pour ces tables.
-- =============================================================================

-- Table de base de l'héritage JPA JOINED des utilisateurs.
-- Le discriminant type_utilisateur indique la sous-classe concrète :
-- COLLABORATEUR ou CLIENT. DIRECTION est un Utilisateur direct.
CREATE TABLE utilisateurs (
    id BIGINT NOT NULL AUTO_INCREMENT,
    type_utilisateur VARCHAR(31) NOT NULL,
    username VARCHAR(100) NOT NULL,
    email VARCHAR(255) NOT NULL,
    mot_de_passe_hache VARCHAR(255) NOT NULL,
    nom VARCHAR(100) NOT NULL,
    prenom VARCHAR(100) NOT NULL,
    role_global VARCHAR(30) NOT NULL,
    actif BOOLEAN NOT NULL DEFAULT TRUE,
    must_change_password BOOLEAN NOT NULL DEFAULT TRUE,
    PRIMARY KEY (id),
    CONSTRAINT uk_utilisateurs_username UNIQUE (username),
    CONSTRAINT uk_utilisateurs_email UNIQUE (email)
);

-- Table spécifique aux collaborateurs (sous-classe de Utilisateur).
-- La clé primaire est aussi une clé étrangère vers utilisateurs (stratégie JOINED).
CREATE TABLE collaborateurs (
    id BIGINT NOT NULL,
    matricule VARCHAR(50) NOT NULL,
    poste VARCHAR(150),
    capacite_hebdo INT NOT NULL DEFAULT 40,
    PRIMARY KEY (id),
    CONSTRAINT uk_collaborateurs_matricule UNIQUE (matricule),
    CONSTRAINT fk_collaborateurs_utilisateur
        FOREIGN KEY (id) REFERENCES utilisateurs (id)
);

-- Organisations clientes (RG14 : un contact ne voit que les projets de son organisation).
CREATE TABLE organisations_clientes (
    id BIGINT NOT NULL AUTO_INCREMENT,
    nom VARCHAR(200) NOT NULL,
    secteur VARCHAR(150),
    PRIMARY KEY (id)
);

-- Contacts clients (sous-classe de Utilisateur) rattachés à une organisation.
CREATE TABLE contacts_clients (
    id BIGINT NOT NULL,
    organisation_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT fk_contacts_organisation
        FOREIGN KEY (organisation_id) REFERENCES organisations_clientes (id)
);

-- Journal d'audit RG17 : aucune API ne modifie ni ne supprime ces lignes.
-- ancienne_valeur / nouvelle_valeur contiennent une photographie JSON lisible.
CREATE TABLE entrees_audit (
    id BIGINT NOT NULL AUTO_INCREMENT,
    date_heure TIMESTAMP(6) NOT NULL,
    type_objet VARCHAR(100) NOT NULL,
    id_objet VARCHAR(100) NOT NULL,
    ancienne_valeur TEXT,
    nouvelle_valeur TEXT,
    auteur_id BIGINT,
    PRIMARY KEY (id),
    CONSTRAINT fk_audit_auteur
        FOREIGN KEY (auteur_id) REFERENCES utilisateurs (id)
);

-- Index de consultation du journal (filtres typeObjet / idObjet / tri par date).
CREATE INDEX idx_audit_type_objet ON entrees_audit (type_objet);
CREATE INDEX idx_audit_id_objet ON entrees_audit (id_objet);
CREATE INDEX idx_audit_date_heure ON entrees_audit (date_heure);
