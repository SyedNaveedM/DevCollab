package com.devcollab.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class GeminiService {

    @Value("${gemini.api-key}")
    private String apiKey;

    @Value("${gemini.api-url}")
    private String apiUrl;

    private final WebClient.Builder webClientBuilder;

    public String generateTaskSuggestions(String projectName, String projectDescription, List<String> existingTasks) {
        if (isApiKeyPlaceholder()) {
            return getMockTaskSuggestions(projectName);
        }

        String prompt = buildTaskSuggestionPrompt(projectName, projectDescription, existingTasks);
        return callGemini(prompt);
    }

    public String reviewCode(String code, String language) {
        if (isApiKeyPlaceholder()) {
            return getMockCodeReview(language);
        }

        String prompt = buildCodeReviewPrompt(code, language);
        return callGemini(prompt);
    }

    private String callGemini(String prompt) {
        try {
            var requestBody = Map.of(
                "contents", List.of(
                    Map.of("parts", List.of(Map.of("text", prompt)))
                ),
                "generationConfig", Map.of(
                    "temperature", 0.7,
                    "maxOutputTokens", 1024
                )
            );

            var response = webClientBuilder.build()
                    .post()
                    .uri(apiUrl + "?key=" + apiKey)
                    .bodyValue(requestBody)
                    .retrieve()
                    .bodyToMono(Map.class)
                    .timeout(Duration.ofSeconds(30))
                    .block();

            if (response != null && response.containsKey("candidates")) {
                List<?> candidates = (List<?>) response.get("candidates");
                if (!candidates.isEmpty()) {
                    Map<?, ?> candidate = (Map<?, ?>) candidates.get(0);
                    Map<?, ?> content = (Map<?, ?>) candidate.get("content");
                    List<?> parts = (List<?>) content.get("parts");
                    Map<?, ?> part = (Map<?, ?>) parts.get(0);
                    String text = (String) part.get("text");
                    log.info("Raw Gemini Response: \n{}", text);
                    return sanitizeJsonResponse(text);
                }
            }
            return "{\"error\": \"Unable to generate suggestions at this time.\"}";
        } catch (Exception e) {
            log.error("Gemini API call failed: {}", e.getMessage());
            return "{\"error\": \"AI service temporarily unavailable. Please try again later.\"}";
        }
    }

    private String sanitizeJsonResponse(String text) {
        if (text == null) return "{}";
        String sanitized = text.trim();
        
        // Remove markdown formatting
        if (sanitized.startsWith("```")) {
            sanitized = sanitized.replaceFirst("^```[a-zA-Z]*\\s*", "");
            if (sanitized.endsWith("```")) {
                sanitized = sanitized.substring(0, sanitized.length() - 3).trim();
            }
        }
        
        // Attempt to extract just the JSON object
        int startIndex = sanitized.indexOf('{');
        int endIndex = sanitized.lastIndexOf('}');
        if (startIndex >= 0 && endIndex >= 0 && startIndex <= endIndex) {
            sanitized = sanitized.substring(startIndex, endIndex + 1);
        }
        
        return sanitized;
    }

    private boolean isApiKeyPlaceholder() {
        return apiKey == null || apiKey.isBlank()
                || apiKey.equals("your-gemini-api-key-here")
                || apiKey.startsWith("your-");
    }

    private String buildTaskSuggestionPrompt(String projectName, String description, List<String> existingTasks) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("You are a project management assistant. Generate 5 specific, actionable task suggestions ");
        prompt.append("for a software development project.\n\n");
        prompt.append("Project Name: ").append(projectName).append("\n");
        prompt.append("Description: ").append(description != null ? description : "No description provided").append("\n");

        if (existingTasks != null && !existingTasks.isEmpty()) {
            prompt.append("Existing tasks (avoid duplicates):\n");
            existingTasks.forEach(t -> prompt.append("- ").append(t).append("\n"));
        }

        prompt.append("\nIMPORTANT: Return STRICTLY valid JSON ONLY. Do not include markdown formatting like ```json. Do not include any explanations or conversational text before or after the JSON.\n");
        prompt.append("Return exactly 5 task suggestions in this JSON format:\n");
        prompt.append("""
                {
                  "suggestions": [
                    {
                      "title": "Task title",
                      "description": "Detailed description of what needs to be done",
                      "priority": "HIGH",
                      "estimatedHours": 4
                    }
                  ]
                }
                """);

        return prompt.toString();
    }

    private String buildCodeReviewPrompt(String code, String language) {
        return String.format("""
                You are an expert code reviewer. Analyze the following %s code and provide a comprehensive review.
                
                ```%s
                %s
                ```
                
                IMPORTANT: Return STRICTLY valid JSON ONLY. Do not include markdown formatting like ```json. Do not include any explanations or conversational text before or after the JSON.
                Provide your review in this JSON format:
                {
                  "summary": "Brief overall assessment",
                  "score": 85,
                  "issues": [
                    {
                      "severity": "HIGH",
                      "type": "Bug",
                      "description": "Issue description",
                      "suggestion": "How to fix it"
                    }
                  ],
                  "strengths": ["List of positive aspects"],
                  "recommendations": ["Overall recommendations"]
                }
                """, language, language, code);
    }

    private String getMockTaskSuggestions(String projectName) {
        return """
                {
                  "suggestions": [
                    {
                      "title": "Set up CI/CD pipeline",
                      "description": "Configure GitHub Actions or Jenkins for automated testing and deployment. Include stages for lint, test, build, and deploy.",
                      "priority": "HIGH",
                      "estimatedHours": 8
                    },
                    {
                      "title": "Implement user authentication flow",
                      "description": "Build login, registration, and password reset flows with JWT token management and secure session handling.",
                      "priority": "HIGH",
                      "estimatedHours": 12
                    },
                    {
                      "title": "Design database schema and run migrations",
                      "description": "Define all entities, relationships, and indexes. Write migration scripts for initial schema setup.",
                      "priority": "HIGH",
                      "estimatedHours": 6
                    },
                    {
                      "title": "Create REST API documentation",
                      "description": "Use OpenAPI/Swagger to document all API endpoints with request/response schemas, authentication requirements, and examples.",
                      "priority": "MEDIUM",
                      "estimatedHours": 4
                    },
                    {
                      "title": "Write unit and integration tests",
                      "description": "Achieve 80%+ test coverage for critical business logic. Include integration tests for API endpoints using test containers.",
                      "priority": "MEDIUM",
                      "estimatedHours": 10
                    }
                  ]
                }
                """;
    }

    private String getMockCodeReview(String language) {
        return """
                {
                  "summary": "The code is generally well-structured but has a few areas for improvement in error handling and performance.",
                  "score": 78,
                  "issues": [
                    {
                      "severity": "HIGH",
                      "type": "Security",
                      "description": "Potential SQL injection vulnerability detected in query construction",
                      "suggestion": "Use parameterized queries or a prepared statement instead of string concatenation"
                    },
                    {
                      "severity": "MEDIUM",
                      "type": "Performance",
                      "description": "N+1 query problem in the loop - database is queried inside iteration",
                      "suggestion": "Use batch operations or eager loading to fetch all required data in a single query"
                    },
                    {
                      "severity": "LOW",
                      "type": "Style",
                      "description": "Variable names are not descriptive enough (e.g., 'x', 'tmp')",
                      "suggestion": "Use meaningful names that describe the variable's purpose"
                    }
                  ],
                  "strengths": [
                    "Good separation of concerns",
                    "Consistent error handling pattern",
                    "Clean function signatures"
                  ],
                  "recommendations": [
                    "Add comprehensive input validation",
                    "Consider adding caching for frequently accessed data",
                    "Add logging for better observability"
                  ]
                }
                """;
    }
}
