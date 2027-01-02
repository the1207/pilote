package com.pilote.audit.service;

import com.pilote.audit.dto.EntreeAuditResponse;
import com.pilote.audit.mapper.AuditMapper;
import com.pilote.audit.model.EntreeAudit;
import com.pilote.audit.repository.EntreeAuditRepository;
import com.pilote.compte.model.Utilisateur;
import com.pilote.compte.repository.UtilisateurRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service central du journal d'audit (RG17).
 *
 * <p>Deux usages :</p>
 * <ul>
 *   <li>{@link #enregistrer} est appelé par l'écouteur d'entités JPA
 *       {@code AuditEntityListener} après validation de la transaction métier
 *       (propagation REQUIRES_NEW). L'auteur est retrouvé à partir du username
 *       capturé dans le contexte de sécurité.</li>
 *   <li>{@link #lister} alimente GET /api/v1/audit réservé à la DIRECTION.</li>
 * </ul>
 */
@Service
public class AuditService {

    private final EntreeAuditRepository entreeAuditRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final AuditMapper auditMapper;

    public AuditService(EntreeAuditRepository entreeAuditRepository,
                        UtilisateurRepository utilisateurRepository,
                        AuditMapper auditMapper) {
        this.entreeAuditRepository = entreeAuditRepository;
        this.utilisateurRepository = utilisateurRepository;
        this.auditMapper = auditMapper;
    }

    /**
     * Écrit une entrée d'audit dans sa propre transaction.
     *
     * @param typeObjet      type d'objet (PROJET, TACHE, COLLABORATEUR...)
     * @param idObjet        identifiant fonctionnel ou technique de l'objet
     * @param ancienneValeur valeur avant (null si création)
     * @param nouvelleValeur valeur après (null si suppression)
     * @param auteurUsername username de l'utilisateur connecté ou null
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void enregistrer(String typeObjet, String idObjet,
                            String ancienneValeur, String nouvelleValeur,
                            String auteurUsername) {
        // L'auteur est rechargé dans la nouvelle transaction pour être une entité gérée.
        Utilisateur auteur = auteurUsername == null
                ? null
                : utilisateurRepository.findByUsername(auteurUsername).orElse(null);
        EntreeAudit entree = EntreeAudit.creer(typeObjet, idObjet,
                ancienneValeur, nouvelleValeur, auteur);
        entreeAuditRepository.save(entree);
    }

    /**
     * Liste paginée et filtrée du journal d'audit.
     *
     * @param typeObjet filtre facultatif sur le type d'objet
     * @param idObjet   filtre facultatif sur l'identifiant d'objet
     * @param pageable  pagination et tri (par défaut dateHeure DESC)
     * @return page de DTO d'audit
     */
    @Transactional(readOnly = true)
    public Page<EntreeAuditResponse> lister(String typeObjet, String idObjet, Pageable pageable) {
        Page<EntreeAudit> page;
        if (typeObjet != null && idObjet != null) {
            page = entreeAuditRepository.findByTypeObjetAndIdObjet(typeObjet, idObjet, pageable);
        } else if (typeObjet != null) {
            page = entreeAuditRepository.findByTypeObjet(typeObjet, pageable);
        } else if (idObjet != null) {
            page = entreeAuditRepository.findByIdObjet(idObjet, pageable);
        } else {
            page = entreeAuditRepository.findAll(pageable);
        }
        // Le mapping lit l'auteur dans la transaction courante (open-in-view=false).
        return page.map(auditMapper::versReponse);
    }
}
