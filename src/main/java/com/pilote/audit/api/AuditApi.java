package com.pilote.audit.api;

import com.pilote.audit.dto.EntreeAuditResponse;
import com.pilote.audit.service.AuditService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * API en lecture seule du journal d'audit (RG17).
 *
 * <p>Route imposée : GET /api/v1/audit?typeObjet=PROJET&idObjet=PRJ-2027-001&page=0.
 * Réservée au rôle global DIRECTION. Aucune route POST/PUT/PATCH/DELETE n'existe :
 * une entrée d'audit ne peut jamais être modifiée ou supprimée par l'API.</p>
 */
@RestController
@RequestMapping("/api/v1/audit")
@Tag(name = "Audit", description = "Journal d'audit consultable par la direction")
public class AuditApi {

    private final AuditService auditService;

    public AuditApi(AuditService auditService) {
        this.auditService = auditService;
    }

    /**
     * Liste paginée du journal, filtrable par type et identifiant d'objet.
     * Tri par défaut : dateHeure décroissante (les événements récents d'abord).
     */
    @GetMapping
    @PreAuthorize("hasRole('DIRECTION')")
    @Operation(summary = "Consulter le journal d'audit",
            description = "Paginated audit log, réservé à la DIRECTION. Filtres facultatifs typeObjet et idObjet.")
    public Page<EntreeAuditResponse> lister(
            @RequestParam(required = false) String typeObjet,
            @RequestParam(required = false) String idObjet,
            @PageableDefault(size = 20, sort = {"dateHeure", "id"}, direction = Sort.Direction.DESC) Pageable pageable) {
        return auditService.lister(typeObjet, idObjet, pageable);
    }
}
