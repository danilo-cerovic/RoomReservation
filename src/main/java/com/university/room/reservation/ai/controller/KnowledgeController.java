package com.university.room.reservation.ai.controller;

import com.university.room.reservation.ai.knowledge.KnowledgeMatch;
import com.university.room.reservation.ai.knowledge.KnowledgeService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/ai/knowledge")
@RequiredArgsConstructor
public class KnowledgeController {

    private final KnowledgeService knowledgeService;

    @PostMapping("/import")
    public ImportResult importGuides() {
        return new ImportResult(knowledgeService.importGuides());
    }

    @PostMapping("/search")
    public List<KnowledgeMatch> search(@RequestBody SearchRequest request) {
        return knowledgeService.search(request.question());
    }

    public record ImportResult(int chunks) {
    }

    public record SearchRequest(String question) {
    }
}
