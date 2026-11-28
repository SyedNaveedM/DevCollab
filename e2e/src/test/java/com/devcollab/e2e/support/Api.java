package com.devcollab.e2e.support;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.microsoft.playwright.APIRequestContext;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.options.RequestOptions;

import java.util.HashMap;
import java.util.Map;

public class Api {

    private static final ObjectMapper JSON = new ObjectMapper();

    private final APIRequestContext request;
    private final String token;

    public Api(APIRequestContext request) {
        this(request, null);
    }

    private Api(APIRequestContext request, String token) {
        this.request = request;
        this.token = token;
    }

    public Api as(TestUser user) {
        return new Api(request, user.accessToken());
    }

    public Api withToken(String token) {
        return new Api(request, token);
    }

    public APIResponse get(String path) {
        return request.get("/api" + path, options(null));
    }

    public APIResponse post(String path, Object data) {
        return request.post("/api" + path, options(data));
    }

    public APIResponse put(String path, Object data) {
        return request.put("/api" + path, options(data));
    }

    public APIResponse delete(String path) {
        return request.delete("/api" + path, options(null));
    }

    public JsonNode register(TestData.NewUser user) {
        return ok(post("/auth/register", Map.of(
                "name", user.name(),
                "email", user.email(),
                "password", user.password())));
    }

    public JsonNode login(String email, String password) {
        return ok(post("/auth/login", Map.of("email", email, "password", password)));
    }

    public JsonNode createProject(String name, String description) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("description", description);
        return ok(post("/projects", body));
    }

    public JsonNode createTask(long projectId, Map<String, Object> task) {
        return ok(post("/projects/" + projectId + "/tasks", task));
    }

    public JsonNode invite(long projectId, String email) {
        return ok(post("/projects/" + projectId + "/invite", Map.of("email", email)));
    }

    public JsonNode addComment(long taskId, String content) {
        return ok(post("/tasks/" + taskId + "/comments", Map.of("content", content)));
    }

    public static JsonNode body(APIResponse response) {
        return body(response.text());
    }

    public static JsonNode body(String json) {
        try {
            return JSON.readTree(json);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Response is not JSON: " + json, e);
        }
    }

    // Setup calls should fail loudly; tests that expect errors use get/post/put/delete directly.
    private static JsonNode ok(APIResponse response) {
        if (!response.ok()) {
            throw new IllegalStateException(response.url() + " returned " + response.status() + ": " + response.text());
        }
        return body(response);
    }

    private RequestOptions options(Object data) {
        RequestOptions options = RequestOptions.create();
        if (token != null) {
            options.setHeader("Authorization", "Bearer " + token);
        }
        if (data != null) {
            options.setData(data);
        }
        return options;
    }
}
