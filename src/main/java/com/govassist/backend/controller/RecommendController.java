package com.govassist.backend.controller;

import com.govassist.backend.service.RagService;

import org.springframework.web.bind.annotation.*;
import tools.jackson.databind.JsonNode;

import java.util.Map;

/** Possible scheme matches for a profile, passed through from the RAG service. */
@RestController
@RequestMapping("/api/recommend")
public class RecommendController {

    private final RagService ragService;

    public RecommendController(RagService ragService) {
        this.ragService = ragService;
    }

    @PostMapping
    public JsonNode recommend(@RequestBody Map<String, Object> profile) {
        return ragService.recommend(profile);
    }
}
