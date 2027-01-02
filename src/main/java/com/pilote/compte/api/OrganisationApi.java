package com.pilote.compte.api;

import com.pilote.compte.dto.ContactClientResponse;
import com.pilote.compte.dto.CreationContactRequest;
import com.pilote.compte.dto.CreationOrganisationRequest;
import com.pilote.compte.dto.OrganisationResponse;
import com.pilote.compte.service.OrganisationService;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

/**
 * Gestion des organisations clientes et de leurs contacts (rôle DIRECTION, S6).
 *
 * <p>Routes imposées : POST /api/v1/organisations (201) et
 * POST /api/v1/organisations/{id}/contacts (201, crée un compte CLIENT avec
 * mot de passe provisoire). Routes de consultation utiles au front-end :
 * GET /api/v1/organisations et GET /api/v1/organisations/{id}/contacts.</p>
 */
@RestController
@RequestMapping("/api/v1/organisations")
@PreAuthorize("hasRole('DIRECTION')")
@Tag(name = "Organisations clientes", description = "Organisations clientes et contacts (DIRECTION)")
public class OrganisationApi {

    private final OrganisationService organisationService;

    public OrganisationApi(OrganisationService organisationService) {
        this.organisationService = organisationService;
    }

    /**
     * Crée une organisation cliente : 201 + Location vers l'organisation créée.
     */
    @PostMapping
    @Operation(summary = "Créer une organisation cliente")
    public ResponseEntity<OrganisationResponse> creerOrganisation(
            @Valid @RequestBody CreationOrganisationRequest requete) {
        OrganisationResponse creee = organisationService.creerOrganisation(requete);
        URI localisation = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(creee.id())
                .toUri();
        return ResponseEntity.created(localisation).body(creee);
    }

    /**
     * Liste paginée des organisations clientes.
     */
    @GetMapping
    @Operation(summary = "Lister les organisations clientes")
    public Page<OrganisationResponse> listerOrganisations(
            @PageableDefault(size = 20, sort = "nom", direction = Sort.Direction.ASC) Pageable pageable) {
        return organisationService.listerOrganisations(pageable);
    }

    /**
     * Crée un contact client rattaché à l'organisation.
     * 201 avec l'identifiant du nouveau compte CLIENT dans le corps.
     */
    @PostMapping("/{id}/contacts")
    @Operation(summary = "Créer un contact client",
            description = "Crée le compte CLIENT avec mot de passe provisoire (mustChangePassword=true)")
    public ResponseEntity<ContactClientResponse> creerContact(
            @PathVariable Long id,
            @Valid @RequestBody CreationContactRequest requete) {
        ContactClientResponse cree = organisationService.creerContact(id, requete);
        URI localisation = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{contactId}")
                .buildAndExpand(cree.id())
                .toUri();
        return ResponseEntity.created(localisation).body(cree);
    }

    /**
     * Liste paginée des contacts d'une organisation cliente.
     */
    @GetMapping("/{id}/contacts")
    @Operation(summary = "Lister les contacts d'une organisation cliente")
    public Page<ContactClientResponse> listerContacts(
            @PathVariable Long id,
            @PageableDefault(size = 20, sort = "nom", direction = Sort.Direction.ASC) Pageable pageable) {
        return organisationService.listerContacts(id, pageable);
    }
}
