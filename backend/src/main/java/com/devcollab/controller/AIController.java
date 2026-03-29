package com.devcollab.controller;

import com.devcollab.service.GeminiService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AIController {

    private final GeminiService geminiService;

    @PostMapping("/suggest-tasks")
    public ResponseEntity<Map<String, String>> suggestTasks(
            @RequestBody Map<String, Object> request,
            @AuthenticationPrincipal UserDetails userDetails) {

        String projectName = (String) request.getOrDefault("projectName", "My Project");
        String projectDescription = (String) request.getOrDefault("projectDescription", "");
        @SuppressWarnings("unchecked")
        List<String> existingTasks = (List<String>) request.getOrDefault("existingTasks", List.of());

        String suggestions = geminiService.generateTaskSuggestions(projectName, projectDescription, existingTasks);
        return ResponseEntity.ok(Map.of("result", suggestions));
    }

    @PostMapping("/review-code")
    public ResponseEntity<Map<String, String>> reviewCode(
            @RequestBody Map<String, String> request,
            @AuthenticationPrincipal UserDetails userDetails) {

        String code = request.getOrDefault("code", "");
        String language = request.getOrDefault("language", "javascript");

        String review = geminiService.reviewCode(code, language);
        return ResponseEntity.ok(Map.of("result", review));
    }
}
