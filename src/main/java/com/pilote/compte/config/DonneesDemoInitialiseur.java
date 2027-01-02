package com.pilote.compte.config;

import com.pilote.compte.enums.RoleGlobal;
import com.pilote.compte.model.Collaborateur;
import com.pilote.compte.model.ContactClient;
import com.pilote.compte.model.OrganisationCliente;
import com.pilote.compte.repository.CollaborateurRepository;
import com.pilote.compte.repository.ContactClientRepository;
import com.pilote.compte.repository.OrganisationClienteRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Données de démonstration du profil Spring "demo" — partie comptes / clients.
 *
 * <p>Au démarrage avec {@code --spring.profiles.active=demo}, la base de ce
 * module est vidée puis remplie avec exactement les comptes du cahier des
 * charges (section 8). Tous les mots de passe valent {@code Pilote2027!} et
 * sont hachés en BCrypt ; mustChangePassword vaut false.</p>
 *
 * <p>Comptes créés : direction (DIRECTION, D001, Koffi Amouzou), ama (C001, Ama
 * Mensah), kodjo (C002, Kodjo Agbeko), yao (C003, Yao Akakpo), efua (C004, Efua
 * Lawson), client.tsevie et client.kara (CLIENT), plus les organisations
 * « Commune de Tsévié » et « Mairie de Kara ».</p>
 *
 * <p>Les projets et tâches de démonstration sont ajoutés par les modules
 * correspondants (branchés sur ces comptes et ces organisations).</p>
 */
@Component
@Profile("demo")
@Order(0)
public class DonneesDemoInitialiseur implements CommandLineRunner {

    private static final Logger journal = LoggerFactory.getLogger(DonneesDemoInitialiseur.class);
    private static final String MOT_DE_PASSE_DEMO = "Pilote2027!";

    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;
    private final CollaborateurRepository collaborateurRepository;
    private final OrganisationClienteRepository organisationRepository;
    private final ContactClientRepository contactClientRepository;

    public DonneesDemoInitialiseur(JdbcTemplate jdbcTemplate,
                                   PasswordEncoder passwordEncoder,
                                   CollaborateurRepository collaborateurRepository,
                                   OrganisationClienteRepository organisationRepository,
                                   ContactClientRepository contactClientRepository) {
        this.jdbcTemplate = jdbcTemplate;
        this.passwordEncoder = passwordEncoder;
        this.collaborateurRepository = collaborateurRepository;
        this.organisationRepository = organisationRepository;
        this.contactClientRepository = contactClientRepository;
    }

    @Override
    public void run(String... args) {
        // 1. Vide d'abord les tables du module en respectant les clés étrangères
        //    (audit -> contacts -> collaborateurs -> organisations -> utilisateurs).
        //    Les autres modules ajouteront leurs propres tables avant ces suppressions.
        jdbcTemplate.update("DELETE FROM entrees_audit");
        jdbcTemplate.update("DELETE FROM contacts_clients");
        jdbcTemplate.update("DELETE FROM collaborateurs");
        jdbcTemplate.update("DELETE FROM organisations_clientes");
        jdbcTemplate.update("DELETE FROM utilisateurs");

        // 2. Collaborateurs NUMERIA (la direction est un collaborateur avec rôle global DIRECTION,
        //    ce qui lui donne le matricule D001 attendu dans GET /me).
        creerCollaborateur("direction", "direction@numeria.tg", "Amouzou", "Koffi",
                RoleGlobal.DIRECTION, "D001", "Directeur", 40);
        creerCollaborateur("ama", "ama@numeria.tg", "Mensah", "Ama",
                RoleGlobal.COLLABORATEUR, "C001", "Cheffe de projet", 40);
        creerCollaborateur("kodjo", "kodjo@numeria.tg", "Agbeko", "Kodjo",
                RoleGlobal.COLLABORATEUR, "C002", "Développeur", 40);
        creerCollaborateur("yao", "yao@numeria.tg", "Akakpo", "Yao",
                RoleGlobal.COLLABORATEUR, "C003", "Développeur", 40);
        creerCollaborateur("efua", "efua@numeria.tg", "Lawson", "Efua",
                RoleGlobal.COLLABORATEUR, "C004", "Designer", 40);

        // 3. Organisations clientes.
        OrganisationCliente tsevie = organisationRepository.save(
                new OrganisationCliente("Commune de Tsévié", "Administration publique"));
        OrganisationCliente kara = organisationRepository.save(
                new OrganisationCliente("Mairie de Kara", "Administration publique"));

        // 4. Contacts clients rattachés à leur organisation.
        creerContact("client.tsevie", "client.tsevie@tsevie.tg", "Kossi", "Afi", tsevie);
        creerContact("client.kara", "client.kara@kara.tg", "Bassa", "Komlan", kara);

        // 5. Le journal d'audit du module démarre vide (l'initialisation système n'est pas une action utilisateur).
        jdbcTemplate.update("DELETE FROM entrees_audit");

        journal.info("Données de démonstration comptes/clients chargées : 5 collaborateurs, "
                + "2 organisations, 2 contacts clients (mot de passe : {})", MOT_DE_PASSE_DEMO);
    }

    private void creerCollaborateur(String username, String email, String nom, String prenom,
                                    RoleGlobal role, String matricule, String poste, int capacite) {
        Collaborateur collaborateur = new Collaborateur(
                username, email, nom, prenom, role, matricule, poste, capacite);
        collaborateur.setMotDePasseHache(passwordEncoder.encode(MOT_DE_PASSE_DEMO));
        collaborateur.setActif(true);
        collaborateur.setMustChangePassword(false);
        collaborateurRepository.save(collaborateur);
    }

    private void creerContact(String username, String email, String nom, String prenom,
                              OrganisationCliente organisation) {
        ContactClient contact = new ContactClient(username, email, nom, prenom, organisation);
        contact.setMotDePasseHache(passwordEncoder.encode(MOT_DE_PASSE_DEMO));
        contact.setActif(true);
        contact.setMustChangePassword(false);
        contactClientRepository.save(contact);
    }
}
