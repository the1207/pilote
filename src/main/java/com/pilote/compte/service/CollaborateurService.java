package com.pilote.compte.service;

import com.pilote.compte.dto.CollaborateurResponse;
import com.pilote.compte.dto.CreationCollaborateurRequest;
import com.pilote.compte.dto.ModificationCollaborateurRequest;
import com.pilote.compte.enums.RoleGlobal;
import com.pilote.compte.mappers.CollaborateurMapper;
import com.pilote.compte.model.Collaborateur;
import com.pilote.compte.repository.CollaborateurRepository;
import com.pilote.compte.repository.UtilisateurRepository;
import com.pilote.commun.exception.ConflitException;
import com.pilote.commun.exception.RessourceIntrouvableException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Gestion des collaborateurs par la direction (S1).
 *
 * <p>Règles et interactions :</p>
 * <ul>
 *   <li>unicité du matricule et de l'email (409 en cas de doublon) ;</li>
 *   <li>création d'un compte avec username dérivé de l'email, mot de passe
 *       provisoire aléatoire haché BCrypt et mustChangePassword=true ;</li>
 *   <li>RG21 : la désactivation met actif=false, sans suppression physique ;</li>
 *   <li>RG17 : création, modification et désactivation sont auditées
 *       automatiquement par AuditEntityListener (aucun appel manuel).</li>
 * </ul>
 */
@Service
@Transactional
public class CollaborateurService {

    private final CollaborateurRepository collaborateurRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final PasswordEncoder passwordEncoder;
    private final GenerateurMotDePasse generateurMotDePasse;
    private final NotificationCompteService notificationCompteService;
    private final CollaborateurMapper collaborateurMapper;

    public CollaborateurService(CollaborateurRepository collaborateurRepository,
                                UtilisateurRepository utilisateurRepository,
                                PasswordEncoder passwordEncoder,
                                GenerateurMotDePasse generateurMotDePasse,
                                NotificationCompteService notificationCompteService,
                                CollaborateurMapper collaborateurMapper) {
        this.collaborateurRepository = collaborateurRepository;
        this.utilisateurRepository = utilisateurRepository;
        this.passwordEncoder = passwordEncoder;
        this.generateurMotDePasse = generateurMotDePasse;
        this.notificationCompteService = notificationCompteService;
        this.collaborateurMapper = collaborateurMapper;
    }

    /**
     * Crée un collaborateur (POST /api/v1/collaborateurs).
     */
    public CollaborateurResponse creer(CreationCollaborateurRequest requete) {
        String matricule = requete.matricule().trim();
        String email = requete.email().trim().toLowerCase();

        // Unicité fonctionnelle : le matricule identifie le collaborateur dans les routes.
        if (collaborateurRepository.existsByMatricule(matricule)) {
            throw new ConflitException("Le matricule " + matricule + " est déjà utilisé");
        }
        // L'unicité email est globale (table utilisateurs : collaborateurs + contacts).
        if (utilisateurRepository.existsByEmail(email)) {
            throw new ConflitException("L'email " + email + " est déjà utilisé");
        }

        // Génère un username libre à partir de la partie locale de l'email.
        String username = genererUsernameUnique(email);
        // Mot de passe provisoire aléatoire, jamais stocké en clair (hachage BCrypt ci-dessous).
        String motDePasseProvisoire = generateurMotDePasse.generer();

        int capacite = requete.capaciteHebdo() == null ? 40 : requete.capaciteHebdo();
        Collaborateur collaborateur = new Collaborateur(
                username, email, requete.nom().trim(), requete.prenom().trim(),
                RoleGlobal.COLLABORATEUR, matricule, requete.poste().trim(), capacite);
        collaborateur.setMotDePasseHache(passwordEncoder.encode(motDePasseProvisoire));
        collaborateur.setActif(true);
        collaborateur.setMustChangePassword(true);

        // save() déclenche l'insertion JOINED (utilisateurs + collaborateurs) et l'audit RG17.
        Collaborateur enregistre = collaborateurRepository.save(collaborateur);

        // Transmission du mot de passe provisoire (console en développement, courriel plus tard).
        notificationCompteService.envoyerMotDePasseProvisoire(email, username, motDePasseProvisoire);

        return collaborateurMapper.versReponse(enregistre);
    }

    /**
     * Met à jour un collaborateur identifié par son matricule.
     */
    public CollaborateurResponse modifier(String matricule, ModificationCollaborateurRequest requete) {
        Collaborateur collaborateur = collaborateurRepository.findByMatricule(matricule)
                .orElseThrow(() -> new RessourceIntrouvableException(
                        "Collaborateur introuvable pour le matricule " + matricule));

        String nouvelEmail = requete.email().trim().toLowerCase();
        // Si l'email change, on vérifie qu'il n'appartient pas à un autre compte.
        if (!nouvelEmail.equalsIgnoreCase(collaborateur.getEmail())
                && utilisateurRepository.existsByEmail(nouvelEmail)) {
            throw new ConflitException("L'email " + nouvelEmail + " est déjà utilisé");
        }

        collaborateur.setNom(requete.nom().trim());
        collaborateur.setPrenom(requete.prenom().trim());
        collaborateur.setEmail(nouvelEmail);
        collaborateur.setPoste(requete.poste().trim());
        if (requete.capaciteHebdo() != null) {
            collaborateur.setCapaciteHebdo(requete.capaciteHebdo());
        }

        Collaborateur enregistre = collaborateurRepository.save(collaborateur);
        return collaborateurMapper.versReponse(enregistre);
    }

    /**
     * Liste paginée des collaborateurs, filtrable par état actif.
     *
     * @param actif    true/false pour filtrer, null pour tous
     * @param pageable page, size, sort fournis par Spring Data Web
     */
    @Transactional(readOnly = true)
    public Page<CollaborateurResponse> lister(Boolean actif, Pageable pageable) {
        Page<Collaborateur> page = actif == null
                ? collaborateurRepository.findAll(pageable)
                : collaborateurRepository.findByActif(actif, pageable);
        return page.map(collaborateurMapper::versReponse);
    }

    /**
     * Désactive un collaborateur (RG21). Aucune suppression physique n'est faite :
     * le compte reste en base pour l'historique et l'audit ; ses tâches non
     * terminées seront signalées « à réaffecter » dans le tableau de bord du chef
     * de projet (module tableau de bord).
     */
    public void desactiver(String matricule) {
        Collaborateur collaborateur = collaborateurRepository.findByMatricule(matricule)
                .orElseThrow(() -> new RessourceIntrouvableException(
                        "Collaborateur introuvable pour le matricule " + matricule));

        if (!collaborateur.isActif()) {
            // Déjà désactivé : opération idempotente, aucune écriture inutile.
            return;
        }
        collaborateur.setActif(false);
        collaborateurRepository.save(collaborateur);
        // La modification d'état est tracée automatiquement par l'écouteur d'audit.
    }

    /**
     * Construit un username unique à partir de la partie locale de l'email.
     * Exemple : "efua.lawson@numeria.tg" -> "efua.lawson", puis "efua.lawson1" si pris.
     */
    private String genererUsernameUnique(String email) {
        int arobase = email.indexOf('@');
        String base = (arobase > 0 ? email.substring(0, arobase) : email)
                .toLowerCase()
                .replaceAll("[^a-z0-9._-]", "");
        if (base.isBlank()) {
            base = "collaborateur";
        }
        String candidat = base;
        int suffixe = 1;
        while (utilisateurRepository.existsByUsername(candidat)) {
            candidat = base + suffixe++;
        }
        return candidat;
    }
}
