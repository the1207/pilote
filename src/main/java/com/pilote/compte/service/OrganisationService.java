package com.pilote.compte.service;

import com.pilote.compte.dto.ContactClientResponse;
import com.pilote.compte.dto.CreationContactRequest;
import com.pilote.compte.dto.CreationOrganisationRequest;
import com.pilote.compte.dto.OrganisationResponse;
import com.pilote.compte.mappers.OrganisationMapper;
import com.pilote.compte.model.ContactClient;
import com.pilote.compte.model.OrganisationCliente;
import com.pilote.compte.repository.ContactClientRepository;
import com.pilote.compte.repository.OrganisationClienteRepository;
import com.pilote.compte.repository.UtilisateurRepository;
import com.pilote.commun.exception.ConflitException;
import com.pilote.commun.exception.RessourceIntrouvableException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gestion des organisations clientes et de leurs contacts (S6, partie direction).
 *
 * <p>RG14 : chaque contact est rattaché à une organisation ; ce rattachement
 * déterminera les projets et documents visibles depuis le portail client.</p>
 * <p>RG17 : créations auditées automatiquement par AuditEntityListener.</p>
 */
@Service
@Transactional
public class OrganisationService {

    private final OrganisationClienteRepository organisationRepository;
    private final ContactClientRepository contactClientRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;
    private final GenerateurMotDePasse generateurMotDePasse;
    private final NotificationCompteService notificationCompteService;
    private final OrganisationMapper organisationMapper;

    public OrganisationService(OrganisationClienteRepository organisationRepository,
                               ContactClientRepository contactClientRepository,
                               UtilisateurRepository utilisateurRepository,
                               PasswordEncoder passwordEncoder,
                               GenerateurMotDePasse generateurMotDePasse,
                               NotificationCompteService notificationCompteService,
                               OrganisationMapper organisationMapper) {
        this.organisationRepository = organisationRepository;
        this.contactClientRepository = contactClientRepository;
        this.utilisateurRepository = utilisateurRepository;
        this.passwordEncoder = passwordEncoder;
        this.generateurMotDePasse = generateurMotDePasse;
        this.notificationCompteService = notificationCompteService;
        this.organisationMapper = organisationMapper;
    }

    /**
     * Crée une organisation cliente (POST /api/v1/organisations).
     */
    public OrganisationResponse creerOrganisation(CreationOrganisationRequest requete) {
        String nom = requete.nom().trim();
        // Évite deux organisations homonymes (comparaison insensible à la casse).
        if (organisationRepository.existsByNomIgnoreCase(nom)) {
            throw new ConflitException("Une organisation nommée '" + nom + "' existe déjà");
        }
        OrganisationCliente organisation = organisationRepository.save(
                new OrganisationCliente(nom, requete.secteur().trim()));
        return organisationMapper.versReponse(organisation);
    }

    /**
     * Liste paginée des organisations clientes.
     */
    @Transactional(readOnly = true)
    public Page<OrganisationResponse> listerOrganisations(Pageable pageable) {
        return organisationRepository.findAll(pageable).map(organisationMapper::versReponse);
    }

    /**
     * Crée un contact client et son compte de connexion (rôle global CLIENT).
     * Le mot de passe provisoire est aléatoire puis haché BCrypt ; le contact
     * devra le changer à sa première connexion.
     */
    public ContactClientResponse creerContact(Long organisationId, CreationContactRequest requete) {
        OrganisationCliente organisation = organisationRepository.findById(organisationId)
                .orElseThrow(() -> new RessourceIntrouvableException(
                        "Organisation introuvable pour l'id " + organisationId));

        String username = requete.username().trim();
        String email = requete.email().trim().toLowerCase();

        // Unicité globale du username et de l'email parmi tous les comptes.
        if (utilisateurRepository.existsByUsername(username)) {
            throw new ConflitException("Le nom d'utilisateur " + username + " est déjà utilisé");
        }
        if (utilisateurRepository.existsByEmail(email)) {
            throw new ConflitException("L'email " + email + " est déjà utilisé");
        }

        String motDePasseProvisoire = generateurMotDePasse.generer();
        ContactClient contact = new ContactClient(
                username, email, requete.nom().trim(), requete.prenom().trim(), organisation);
        contact.setMotDePasseHache(passwordEncoder.encode(motDePasseProvisoire));
        contact.setActif(true);
        contact.setMustChangePassword(true);

        ContactClient enregistre = contactClientRepository.save(contact);
        // Audit automatique de la création + notification du mot de passe provisoire.
        notificationCompteService.envoyerMotDePasseProvisoire(email, username, motDePasseProvisoire);

        return organisationMapper.versReponseContact(enregistre);
    }

    /**
     * Liste paginée des contacts d'une organisation cliente.
     */
    @Transactional(readOnly = true)
    public Page<ContactClientResponse> listerContacts(Long organisationId, Pageable pageable) {
        if (!organisationRepository.existsById(organisationId)) {
            throw new RessourceIntrouvableException(
                    "Organisation introuvable pour l'id " + organisationId);
        }
        return contactClientRepository.findByOrganisationId(organisationId, pageable)
                .map(organisationMapper::versReponseContact);
    }
}
