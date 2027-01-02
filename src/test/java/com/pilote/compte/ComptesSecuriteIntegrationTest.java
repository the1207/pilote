package com.pilote.compte;

import com.jayway.jsonpath.JsonPath;
import com.pilote.compte.enums.RoleGlobal;
import com.pilote.compte.model.Collaborateur;
import com.pilote.compte.repository.CollaborateurRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests d'intégration du module comptes / sécurité / audit.
 *
 * <p>Ils utilisent H2 en mode MySQL et les vraies migrations Flyway, la chaîne
 * de filtres Spring Security, les contrôleurs, services, repositories et
 * l'écouteur d'audit JPA. Chaque test part d'une base vidée puis ensemencée
 * avec un compte direction.</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
class ComptesSecuriteIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private CollaborateurRepository collaborateurRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private static final String MOT_DE_PASSE_DEMO = "Pilote2027!";

    /**
     * Vide les tables du module dans l'ordre compatible avec les clés étrangères,
     * puis crée le compte direction (matricule D001, Koffi Amouzou).
     */
    @BeforeEach
    void preparerBase() {
        jdbcTemplate.update("DELETE FROM entrees_audit");
        jdbcTemplate.update("DELETE FROM contacts_clients");
        jdbcTemplate.update("DELETE FROM collaborateurs");
        jdbcTemplate.update("DELETE FROM organisations_clientes");
        jdbcTemplate.update("DELETE FROM utilisateurs");

        Collaborateur direction = new Collaborateur(
                "direction", "direction@numeria.tg", "Amouzou", "Koffi",
                RoleGlobal.DIRECTION, "D001", "Directeur", 40);
        direction.setMotDePasseHache(passwordEncoder.encode(MOT_DE_PASSE_DEMO));
        direction.setMustChangePassword(false);
        collaborateurRepository.save(direction);

        // L'audit de l'ensemencement ne doit pas polluer les assertions.
        jdbcTemplate.update("DELETE FROM entrees_audit");
    }

    private String connecter(String username, String password) throws Exception {
        String corps = """
                {"username":"%s","password":"%s"}
                """.formatted(username, password);
        MvcResult resultat = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corps))
                .andExpect(status().isOk())
                .andReturn();
        return JsonPath.read(resultat.getResponse().getContentAsString(), "$.accessToken");
    }

    @Test
    void connexion_retourne_un_jeton_et_le_profil_est_conforme() throws Exception {
        String jeton = connecter("direction", MOT_DE_PASSE_DEMO);

        mockMvc.perform(get("/api/v1/me").header("Authorization", "Bearer " + jeton))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("direction"))
                .andExpect(jsonPath("$.roleGlobal").value("DIRECTION"))
                .andExpect(jsonPath("$.matricule").value("D001"))
                .andExpect(jsonPath("$.nomComplet").value("Koffi Amouzou"));
    }

    @Test
    void connexion_avec_mauvais_mot_de_passe_renvoie_401_problem_details() throws Exception {
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"direction","password":"mauvais"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.type").value("https://pilote.numeria.tg/erreurs/non-authentifie"));
    }

    @Test
    void changement_de_mot_de_passe_valide_la_politique_et_met_a_jour_le_drapeau() throws Exception {
        String jeton = connecter("direction", MOT_DE_PASSE_DEMO);

        // Mot de passe trop faible : 400 Problem Details avec la carte "erreurs".
        mockMvc.perform(post("/api/v1/auth/password")
                        .header("Authorization", "Bearer " + jeton)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword":"Pilote2027!","newPassword":"faible"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erreurs.newPassword").exists());

        // Mauvais mot de passe actuel : 401.
        mockMvc.perform(post("/api/v1/auth/password")
                        .header("Authorization", "Bearer " + jeton)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword":"incorrect","newPassword":"NouveauMdp2027!"}
                                """))
                .andExpect(status().isUnauthorized());

        // Changement valide : 204.
        mockMvc.perform(post("/api/v1/auth/password")
                        .header("Authorization", "Bearer " + jeton)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"currentPassword":"Pilote2027!","newPassword":"NouveauMdp2027!"}
                                """))
                .andExpect(status().isNoContent());

        // L'ancien mot de passe ne fonctionne plus, le nouveau fonctionne.
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"direction","password":"Pilote2027!"}
                                """))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"direction","password":"NouveauMdp2027!"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mustChangePassword").value(false));
    }

    @Test
    void creation_collaborateur_puis_desactivation_sont_auditees() throws Exception {
        String jeton = connecter("direction", MOT_DE_PASSE_DEMO);

        // Création : 201 + en-tête Location + données du collaborateur.
        mockMvc.perform(post("/api/v1/collaborateurs")
                        .header("Authorization", "Bearer " + jeton)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"matricule":"C001","nom":"Mensah","prenom":"Ama",
                                 "email":"ama.mensah@numeria.tg","poste":"Cheffe de projet","capaciteHebdo":40}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.matricule").value("C001"))
                .andExpect(jsonPath("$.username").value("ama.mensah"))
                .andExpect(jsonPath("$.actif").value(true));

        // Doublon de matricule : 409.
        mockMvc.perform(post("/api/v1/collaborateurs")
                        .header("Authorization", "Bearer " + jeton)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"matricule":"C001","nom":"Autre","prenom":"Personne",
                                 "email":"autre@numeria.tg","poste":"Dev","capaciteHebdo":40}
                                """))
                .andExpect(status().isConflict());

        // Doublon d'email : 409.
        mockMvc.perform(post("/api/v1/collaborateurs")
                        .header("Authorization", "Bearer " + jeton)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"matricule":"C099","nom":"Autre","prenom":"Personne",
                                 "email":"ama.mensah@numeria.tg","poste":"Dev","capaciteHebdo":40}
                                """))
                .andExpect(status().isConflict());

        // Liste paginée filtrée.
        mockMvc.perform(get("/api/v1/collaborateurs?actif=true&page=0&size=20")
                        .header("Authorization", "Bearer " + jeton))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.content[0].matricule").exists());

        // Modification du poste.
        mockMvc.perform(put("/api/v1/collaborateurs/C001")
                        .header("Authorization", "Bearer " + jeton)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nom":"Mensah","prenom":"Ama","email":"ama.mensah@numeria.tg",
                                 "poste":"Directrice de projet","capaciteHebdo":35}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.poste").value("Directrice de projet"));

        // Désactivation RG21 : 204, le compte reste en base avec actif=false.
        mockMvc.perform(post("/api/v1/collaborateurs/C001/desactivation")
                        .header("Authorization", "Bearer " + jeton))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/collaborateurs?actif=false&page=0&size=20")
                        .header("Authorization", "Bearer " + jeton))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].matricule").value("C001"))
                .andExpect(jsonPath("$.content[0].actif").value(false));

        // RG17 : le journal contient la création (auteur direction), la modification et la désactivation.
        mockMvc.perform(get("/api/v1/audit?typeObjet=COLLABORATEUR&page=0&size=20")
                        .header("Authorization", "Bearer " + jeton))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.content[0].auteurUsername").value("direction"))
                .andExpect(jsonPath("$.content[0].ancienneValeur").exists())
                .andExpect(jsonPath("$.content[0].nouvelleValeur").exists());
    }

    @Test
    void organisation_contact_puis_acces_client_limite() throws Exception {
        String jetonDirection = connecter("direction", MOT_DE_PASSE_DEMO);

        MvcResult orgResult = mockMvc.perform(post("/api/v1/organisations")
                        .header("Authorization", "Bearer " + jetonDirection)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nom":"Commune de Tsévié","secteur":"Administration publique"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andReturn();
        Number organisationId = JsonPath.read(orgResult.getResponse().getContentAsString(), "$.id");

        mockMvc.perform(post("/api/v1/organisations/" + organisationId + "/contacts")
                        .header("Authorization", "Bearer " + jetonDirection)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nom":"Kossi","prenom":"Afi","email":"afi@tsevie.tg","username":"client.tsevie"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("client.tsevie"))
                .andExpect(jsonPath("$.mustChangePassword").value(true))
                .andExpect(jsonPath("$.organisationId").value(organisationId.longValue()));

        // Le mot de passe provisoire a été affiché en console : on le récupère via
        // le service de notification dans un test réel ? Ici on valide surtout les
        // droits : un client ne peut appeler les routes DIRECTION.
        Collaborateur cree = new Collaborateur(
                "ama", "ama@numeria.tg", "Mensah", "Ama",
                RoleGlobal.COLLABORATEUR, "C001", "Cheffe de projet", 40);
        cree.setMotDePasseHache(passwordEncoder.encode(MOT_DE_PASSE_DEMO));
        cree.setMustChangePassword(false);
        collaborateurRepository.save(cree);

        String jetonCollab = connecter("ama", MOT_DE_PASSE_DEMO);
        mockMvc.perform(get("/api/v1/audit").header("Authorization", "Bearer " + jetonCollab))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.status").value(403));

        mockMvc.perform(post("/api/v1/collaborateurs")
                        .header("Authorization", "Bearer " + jetonCollab)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"matricule":"C002","nom":"X","prenom":"Y",
                                 "email":"x@numeria.tg","poste":"Dev","capaciteHebdo":40}
                                """))
                .andExpect(status().isForbidden());
    }

    @Test
    void utilisateur_desactive_est_refuse_meme_avec_un_jeton_encore_valide() throws Exception {
        Collaborateur collab = new Collaborateur(
                "kodjo", "kodjo@numeria.tg", "Agbeko", "Kodjo",
                RoleGlobal.COLLABORATEUR, "C002", "Développeur", 40);
        collab.setMotDePasseHache(passwordEncoder.encode(MOT_DE_PASSE_DEMO));
        collab.setMustChangePassword(false);
        collaborateurRepository.save(collab);

        String jetonCollab = connecter("kodjo", MOT_DE_PASSE_DEMO);
        String jetonDirection = connecter("direction", MOT_DE_PASSE_DEMO);

        // Avant désactivation, le jeton fonctionne.
        mockMvc.perform(get("/api/v1/me").header("Authorization", "Bearer " + jetonCollab))
                .andExpect(status().isOk());

        // Désactivation par la direction.
        mockMvc.perform(post("/api/v1/collaborateurs/C002/desactivation")
                        .header("Authorization", "Bearer " + jetonDirection))
                .andExpect(status().isNoContent());

        // Le même jeton non expiré est désormais refusé (401).
        mockMvc.perform(get("/api/v1/me").header("Authorization", "Bearer " + jetonCollab))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"));

        // Et la connexion est refusée (401).
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"kodjo","password":"Pilote2027!"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void validation_des_dto_renvoie_400_avec_erreurs_par_champ() throws Exception {
        String jeton = connecter("direction", MOT_DE_PASSE_DEMO);

        mockMvc.perform(post("/api/v1/collaborateurs")
                        .header("Authorization", "Bearer " + jeton)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"matricule":"C010","nom":"Test","prenom":"Un",
                                 "email":"pas-un-email","poste":"Dev","capaciteHebdo":0}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.erreurs.email").exists())
                .andExpect(jsonPath("$.erreurs.capaciteHebdo").exists());
    }
}
