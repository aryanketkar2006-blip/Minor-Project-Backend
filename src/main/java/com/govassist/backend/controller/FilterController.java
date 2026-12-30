package com.govassist.backend.controller;

import com.govassist.backend.dto.RagFiltersResponse;
import com.govassist.backend.service.RagService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/filters")
public class FilterController {

    private final RagService ragService;

    public FilterController(RagService ragService) {
        this.ragService = ragService;
    }

    @GetMapping
    public ResponseEntity<RagFiltersResponse> getFilters() {
        return ResponseEntity.ok(ragService.getFilters());
    }
}