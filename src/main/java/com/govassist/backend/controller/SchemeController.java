package com.govassist.backend.controller;

import com.govassist.backend.service.RagService;

import org.springframework.web.bind.annotation.*;
import tools.jackson.databind.JsonNode;

import java.util.Map;

/** Scheme catalogue and details, passed through from the RAG service. */
@RestController
@RequestMapping("/api/schemes")
public class SchemeController {

    private final RagService ragService;

    public SchemeController(RagService ragService) {
        this.ragService = ragService;
    }

    @GetMapping
    public JsonNode getSchemes(@RequestParam Map<String, String> params) {
        return ragService.getSchemes(params);
    }

    @GetMapping("/{id}")
    public JsonNode getScheme(@PathVariable("id") String id) {
        return ragService.getScheme(id);
    }
}
