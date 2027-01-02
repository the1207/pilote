package com.pilote.audit.serialisation;

import com.pilote.compte.model.Collaborateur;
import com.pilote.compte.model.ContactClient;
import com.pilote.compte.model.OrganisationCliente;
import com.pilote.compte.model.Utilisateur;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Produit la photographie JSON lisible d'une entité pour le journal d'audit.
 *
 * <p>Le mot de passe haché n'est jamais inclus (protection contre la fuite de
 * secrets dans le journal). Les relations paresseuses ne sont pas sérialisées
 * directement : seule l'identifiant de l'organisation est ajouté pour un contact
 * client, ce qui évite toute requête SQL supplémentaire et tout cycle infini.</p>
 *
 * <p>Extensible : les autres modules peuvent ajouter leurs entités ici ou fournir
 * leur propre sérialiseur ; par défaut on enregistre classe + identifiant.</p>
 */
@Component
public class AuditSerialiseur {

    private final ObjectMapper objectMapper;

    public AuditSerialiseur(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    /**
     * Sérialise une entité auditée en JSON. Retourne null si l'entité est null.
     */
    public String serialiser(Object entite) {
        if (entite == null) {
            return null;
        }
        Map<String, Object> valeurs = new LinkedHashMap<>();

        // Collaborateur : on inclut les champs du compte parent et les champs propres.
        if (entite instanceof Collaborateur c) {
            valeurs.put("id", c.getId());
            valeurs.put("type", "COLLABORATEUR");
            valeurs.put("username", c.getUsername());
            valeurs.put("email", c.getEmail());
            valeurs.put("nom", c.getNom());
            valeurs.put("prenom", c.getPrenom());
            valeurs.put("roleGlobal", c.getRoleGlobal());
            valeurs.put("actif", c.isActif());
            valeurs.put("mustChangePassword", c.isMustChangePassword());
            valeurs.put("matricule", c.getMatricule());
            valeurs.put("poste", c.getPoste());
            valeurs.put("capaciteHebdo", c.getCapaciteHebdo());
        } else if (entite instanceof ContactClient c) {
            // ContactClient : on expose seulement l'id de l'organisation (pas la proxy LAZY).
            valeurs.put("id", c.getId());
            valeurs.put("type", "CONTACT_CLIENT");
            valeurs.put("username", c.getUsername());
            valeurs.put("email", c.getEmail());
            valeurs.put("nom", c.getNom());
            valeurs.put("prenom", c.getPrenom());
            valeurs.put("roleGlobal", c.getRoleGlobal());
            valeurs.put("actif", c.isActif());
            valeurs.put("mustChangePassword", c.isMustChangePassword());
            valeurs.put("organisationId",
                    c.getOrganisation() == null ? null : c.getOrganisation().getId());
        } else if (entite instanceof Utilisateur u) {
            valeurs.put("id", u.getId());
            valeurs.put("type", "UTILISATEUR");
            valeurs.put("username", u.getUsername());
            valeurs.put("email", u.getEmail());
            valeurs.put("nom", u.getNom());
            valeurs.put("prenom", u.getPrenom());
            valeurs.put("roleGlobal", u.getRoleGlobal());
            valeurs.put("actif", u.isActif());
            valeurs.put("mustChangePassword", u.isMustChangePassword());
        } else if (entite instanceof OrganisationCliente o) {
            valeurs.put("id", o.getId());
            valeurs.put("type", "ORGANISATION");
            valeurs.put("nom", o.getNom());
            valeurs.put("secteur", o.getSecteur());
        } else {
            // Fallback générique pour un futur type d'objet (Projet, Tache...).
            valeurs.put("classe", entite.getClass().getSimpleName());
            valeurs.put("id", AuditServiceLocator.extraireIdentifiant(entite));
        }

        try {
            // Jackson 3 (Spring Boot 4) : écrit la Map en JSON compact.
            return objectMapper.writeValueAsString(valeurs);
        } catch (Exception ex) {
            // En cas d'échec de sérialisation, on conserve une représentation texte.
            return valeurs.toString();
        }
    }
}
