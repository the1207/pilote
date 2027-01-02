package com.pilote.compte.api;

import com.pilote.compte.dto.CollaborateurResponse;
import com.pilote.compte.dto.CreationCollaborateurRequest;
import com.pilote.compte.dto.ModificationCollaborateurRequest;
import com.pilote.compte.service.CollaborateurService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

/**
 * Gestion des collaborateurs (rôle global DIRECTION).
 *
 * <p>Routes imposées par le contrat :</p>
 * <ul>
 *   <li>POST /api/v1/collaborateurs -> 201, 400, 409 si matricule/email déjà utilisé ;</li>
 *   <li>GET /api/v1/collaborateurs?actif=true&page=0&size=20 -> 200 page ;</li>
 *   <li>POST /api/v1/collaborateurs/{matricule}/desactivation -> 204 (RG21).</li>
 * </ul>
 * <p>Route complémentaire S1 : PUT /api/v1/collaborateurs/{matricule} pour la modification.</p>
 *
 * <p>@PreAuthorize au niveau de la classe : un collaborateur, un client ou un
 * anonyme reçoit 403/401 avant même d'entrer dans la méthode (défense serveur).</p>
 */
@RestController
@RequestMapping("/api/v1/collaborateurs")
@PreAuthorize("hasRole('DIRECTION')")
@Tag(name = "Collaborateurs", description = "Gestion des collaborateurs par la direction")
public class CollaborateurApi {

    private final CollaborateurService collaborateurService;

    public CollaborateurApi(CollaborateurService collaborateurService) {
        this.collaborateurService = collaborateurService;
    }

    /**
     * Crée un collaborateur. Retourne 201 avec l'en-tête Location pointant vers
     * la ressource (ici la collection, car le matricule n'est pas un id numérique).
     */
    @PostMapping
    @Operation(summary = "Créer un collaborateur",
            description = "Crée le compte avec mot de passe provisoire. 409 si matricule ou email déjà utilisé.")
    public ResponseEntity<CollaborateurResponse> creer(@Valid @RequestBody CreationCollaborateurRequest requete) {
        CollaborateurResponse cree = collaborateurService.creer(requete);
        // En-tête Location exigé pour toute création.
        URI localisation = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{matricule}")
                .buildAndExpand(cree.matricule())
                .toUri();
        return ResponseEntity.created(localisation).body(cree);
    }

    /**
     * Liste paginée et filtrable par état actif.
     * Exemple : GET /api/v1/collaborateurs?actif=true&page=0&size=20
     */
    @GetMapping
    @Operation(summary = "Lister les collaborateurs", description = "Pagination page/size/sort et filtre actif")
    public Page<CollaborateurResponse> lister(
            @RequestParam(required = false) Boolean actif,
            @PageableDefault(size = 20, sort = "matricule", direction = Sort.Direction.ASC) Pageable pageable) {
        return collaborateurService.lister(actif, pageable);
    }

    /**
     * Modifie les informations d'un collaborateur existant (S1).
     */
    @PutMapping("/{matricule}")
    @Operation(summary = "Modifier un collaborateur")
    public CollaborateurResponse modifier(@PathVariable String matricule,
                                          @Valid @RequestBody ModificationCollaborateurRequest requete) {
        return collaborateurService.modifier(matricule, requete);
    }

    /**
     * Désactive un collaborateur (RG21) : 204 sans corps.
     * Aucune suppression physique n'est effectuée.
     */
    @PostMapping("/{matricule}/desactivation")
    @Operation(summary = "Désactiver un collaborateur", description = "RG21 : désactivation sans suppression physique")
    public ResponseEntity<Void> desactiver(@PathVariable String matricule) {
        collaborateurService.desactiver(matricule);
        return ResponseEntity.noContent().build();
    }
}
