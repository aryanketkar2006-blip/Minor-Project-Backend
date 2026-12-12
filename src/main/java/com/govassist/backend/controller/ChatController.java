
package com.govassist.backend.controller;

import com.govassist.backend.dto.RagChatRequest;
import com.govassist.backend.dto.RagChatResponse;
import com.govassist.backend.service.RagService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final RagService ragService;

    public ChatController(RagService ragService) {
        this.ragService = ragService;
    }

    @PostMapping
    public ResponseEntity<RagChatResponse> chat(
            @Valid @RequestBody RagChatRequest request
    ) {
        RagChatResponse response = ragService.chat(request);

        return ResponseEntity.ok(response);
    }
}
