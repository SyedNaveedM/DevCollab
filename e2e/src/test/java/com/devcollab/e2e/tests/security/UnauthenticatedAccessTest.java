package com.devcollab.e2e.tests.security;

import com.devcollab.e2e.pages.LoginPage;
import com.devcollab.e2e.support.BaseTest;
import com.devcollab.e2e.support.TestData;
import com.devcollab.e2e.support.TestUser;
import com.microsoft.playwright.APIResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("security")
class UnauthenticatedAccessTest extends BaseTest {

    @ParameterizedTest(name = "SEC-01: Opening {0} while logged out redirects to the login page")
    @ValueSource(strings = {"/dashboard", "/projects/1"})
    void protectedPagesRedirectToLogin(String path) {
        page.navigate(path);

        assertThat(page).hasURL(Pattern.compile("/login$"));
        assertThat(new LoginPage(page).signInButton).isVisible();
    }

    static Stream<Arguments> endpoints() {
        Map<String, String> task = Map.of("title", "Sneaky task");
        return Stream.of(
                Arguments.of("GET", "/projects", null),
                Arguments.of("POST", "/projects", Map.of("name", "Sneaky project")),
                Arguments.of("GET", "/projects/{project}", null),
                Arguments.of("PUT", "/projects/{project}", Map.of("name", "Renamed")),
                Arguments.of("DELETE", "/projects/{project}", null),
                Arguments.of("GET", "/projects/{project}/members", null),
                Arguments.of("POST", "/projects/{project}/invite", Map.of("email", "someone@test.io")),
                Arguments.of("DELETE", "/projects/{project}/members/{owner}", null),
                Arguments.of("GET", "/projects/{project}/tasks", null),
                Arguments.of("GET", "/projects/{project}/tasks/paged", null),
                Arguments.of("GET", "/projects/{project}/tasks/{task}", null),
                Arguments.of("POST", "/projects/{project}/tasks", task),
                Arguments.of("PUT", "/projects/{project}/tasks/{task}", task),
                Arguments.of("DELETE", "/projects/{project}/tasks/{task}", null),
                Arguments.of("GET", "/tasks/{task}/comments", null),
                Arguments.of("POST", "/tasks/{task}/comments", Map.of("content", "Sneaky comment")),
                Arguments.of("PUT", "/tasks/{task}/comments/{comment}", Map.of("content", "Edited")),
                Arguments.of("DELETE", "/tasks/{task}/comments/{comment}", null),
                Arguments.of("GET", "/projects/{project}/activity", null));
    }

    @ParameterizedTest(name = "SEC-13: {0} {1} without a token is rejected and changes nothing")
    @MethodSource("endpoints")
    void apiRejectsRequestsWithoutToken(String method, String pathTemplate, Object body) {
        TestUser owner = registerUser();
        long projectId = api.as(owner).createProject(TestData.newProjectName(), null).get("id").asLong();
        long taskId = api.as(owner).createTask(projectId, Map.of("title", TestData.newTaskTitle())).get("id").asLong();
        long commentId = api.as(owner).addComment(taskId, "Original comment").get("id").asLong();
        String path = pathTemplate
                .replace("{project}", String.valueOf(projectId))
                .replace("{task}", String.valueOf(taskId))
                .replace("{comment}", String.valueOf(commentId))
                .replace("{owner}", String.valueOf(owner.id()));

        APIResponse response = switch (method) {
            case "GET" -> api.get(path);
            case "POST" -> api.post(path, body);
            case "PUT" -> api.put(path, body);
            default -> api.delete(path);
        };

        assertTrue(response.status() == 401 || response.status() == 403,
                "expected 401 or 403 but got " + response.status() + ": " + response.text());
        assertTrue(db.projectById(projectId).isPresent(), "project should still exist");
        assertEquals(1, db.count("SELECT COUNT(*) FROM tasks WHERE project_id = ?", projectId));
        assertEquals(1, db.membersOf(projectId).size());
        assertEquals("Original comment", db.commentsOf(taskId).get(0).get("content"));
    }
}
