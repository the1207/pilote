package com.pilote.compte;

import com.pilote.compte.enums.RoleGlobal;
import com.pilote.compte.model.Collaborateur;
import com.pilote.compte.model.ContactClient;
import com.pilote.compte.repository.CollaborateurRepository;
import com.pilote.compte.repository.ContactClientRepository;
import com.pilote.compte.repository.OrganisationClienteRepository;
import com.pilote.compte.repository.UtilisateurRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Vérifie que le profil Spring "demo" charge exactement les comptes, organisations
 * et contacts clients attendus par le cahier des charges (section 8).
 *
 * <p>Contexte Spring dédié (profil demo) pour ne pas interférer avec les autres
 * tests d'intégration. La base H2 de test est vidée par DonneesDemoInitialiseur
 * au démarrage, puis chaque compte est contrôlé.</p>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("demo")
class ProfilDemoTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UtilisateurRepository utilisateurRepository;

    @Autowired
    private CollaborateurRepository collaborateurRepository;

    @Autowired
    private ContactClientRepository contactClientRepository;

    @Autowired
    private OrganisationClienteRepository organisationRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void le_profil_demo_charge_les_comptes_et_organisations_attendus() throws Exception {
        // 7 comptes au total : 5 collaborateurs (dont direction) + 2 contacts clients.
        assertThat(utilisateurRepository.count()).isEqualTo(7);
        assertThat(organisationRepository.count()).isEqualTo(2);
        assertThat(contactClientRepository.count()).isEqualTo(2);

        Collaborateur direction = collaborateurRepository.findByMatricule("D001").orElseThrow();
        assertThat(direction.getUsername()).isEqualTo("direction");
        assertThat(direction.getRoleGlobal()).isEqualTo(RoleGlobal.DIRECTION);
        assertThat(direction.isActif()).isTrue();
        assertThat(direction.isMustChangePassword()).isFalse();
        assertThat(passwordEncoder.matches("Pilote2027!", direction.getMotDePasseHache())).isTrue();

        assertThat(collaborateurRepository.findByMatricule("C001").orElseThrow().getUsername()).isEqualTo("ama");
        assertThat(collaborateurRepository.findByMatricule("C002").orElseThrow().getUsername()).isEqualTo("kodjo");
        assertThat(collaborateurRepository.findByMatricule("C003").orElseThrow().getUsername()).isEqualTo("yao");
        assertThat(collaborateurRepository.findByMatricule("C004").orElseThrow().getUsername()).isEqualTo("efua");

        ContactClient contactTsevie = contactClientRepository.findByOrganisationId(
                organisationRepository.findAll().stream()
                        .filter(o -> o.getNom().equals("Commune de Tsévié"))
                        .findFirst().orElseThrow().getId(),
                org.springframework.data.domain.PageRequest.of(0, 10)).getContent().get(0);
        assertThat(contactTsevie.getUsername()).isEqualTo("client.tsevie");
        assertThat(contactTsevie.getRoleGlobal()).isEqualTo(RoleGlobal.CLIENT);
        assertThat(contactTsevie.isMustChangePassword()).isFalse();
        assertThat(passwordEncoder.matches("Pilote2027!", contactTsevie.getMotDePasseHache())).isTrue();

        // Connexion réelle avec les identifiants de démonstration.
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"direction","password":"Pilote2027!"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mustChangePassword").value(false));

        String jetonClient = com.jayway.jsonpath.JsonPath.read(
                mockMvc.perform(post("/api/v1/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                        {"username":"client.tsevie","password":"Pilote2027!"}
                                        """))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString(),
                "$.accessToken");

        mockMvc.perform(get("/api/v1/me").header("Authorization", "Bearer " + jetonClient))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("client.tsevie"))
                .andExpect(jsonPath("$.roleGlobal").value("CLIENT"))
                .andExpect(jsonPath("$.matricule").doesNotExist());
    }
}
