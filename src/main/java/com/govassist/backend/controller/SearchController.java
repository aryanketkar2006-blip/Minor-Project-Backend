package com.govassist.backend.controller;

import com.govassist.backend.dto.RagSearchRequest;
import com.govassist.backend.dto.RagSource;
import com.govassist.backend.service.RagService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Scheme search backed by the RAG service's {@code /v1/search}. */
@RestController
@RequestMapping("/api/search")
public class SearchController {

    private final RagService ragService;

    public SearchController(RagService ragService) {
        this.ragService = ragService;
    }

    /**
     * Returns the matching sources as a bare JSON array (possibly empty).
     * Requires a valid JWT (enforced by the security filter chain); it needs no
     * stored user data, so no profile lookup happens here.
     */
    @PostMapping
    public ResponseEntity<List<RagSource>> search(
            @Valid @RequestBody RagSearchRequest request) {

        List<RagSource> sources = ragService.search(
                request.getQuery(),
                request.getState(),
                request.getSchemeName(),
                request.getTopK()
        );

        return ResponseEntity.ok(sources);
    }
}
