package com.devcollab.e2e.tests.security;

import com.devcollab.e2e.pages.ProjectPage;
import com.devcollab.e2e.support.BaseTest;
import com.devcollab.e2e.support.TestData;
import com.devcollab.e2e.support.TestUser;
import com.microsoft.playwright.APIResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Map;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// An outsider (signed in, but not a member) tries to read or change another user's project.
@Tag("security")
class AccessControlTest extends BaseTest {

    private TestUser owner;
    private TestUser outsider;
    private long projectId;
    private long taskId;
    private String taskTitle;

    @BeforeEach
    void createOwnerProjectAndOutsider() {
        owner = registerUser();
        outsider = registerUser();
        projectId = api.as(owner).createProject(TestData.newProjectName(), null).get("id").asLong();
        taskTitle = TestData.newTaskTitle();
        taskId = api.as(owner).createTask(projectId, Map.of("title", taskTitle)).get("id").asLong();
        api.as(owner).addComment(taskId, "Owner's comment");
    }

    @Test
    @DisplayName("SEC-02: An outsider cannot open another user's project, its members or its tasks")
    void outsiderCannotOpenProject() {
        openLoggedInAs(outsider);
        ProjectPage project = new ProjectPage(page).open(projectId);

        assertThat(project.notFound).isVisible();
        assertEquals(403, api.as(outsider).get("/projects/" + projectId).status());
        assertEquals(403, api.as(outsider).get("/projects/" + projectId + "/members").status());
        assertEquals(403, api.as(outsider).get("/projects/" + projectId + "/tasks/" + taskId).status());
    }

    @ParameterizedTest(name = "SEC-03: An outsider cannot list another project''s tasks through {0} [B2]")
    @ValueSource(strings = {"/tasks", "/tasks/paged"})
    void outsiderCannotListTasks(String path) {
        APIResponse response = api.as(outsider).get("/projects/" + projectId + path);

        assertEquals(403, response.status(), "task list leaked to an outsider: " + response.text());
    }

    @Test
    @DisplayName("SEC-04: An outsider cannot read another project's activity feed [B2]")
    void outsiderCannotReadActivity() {
        APIResponse response = api.as(outsider).get("/projects/" + projectId + "/activity");

        assertEquals(403, response.status(), "activity feed leaked to an outsider: " + response.text());
    }

    @Test
    @DisplayName("SEC-05: An outsider cannot read the comments on another project's task [B2]")
    void outsiderCannotReadComments() {
        APIResponse response = api.as(outsider).get("/tasks/" + taskId + "/comments");

        assertEquals(403, response.status(), "comments leaked to an outsider: " + response.text());
    }

    @Test
    @DisplayName("SEC-05: An outsider cannot comment on another project's task [B2]")
    void outsiderCannotComment() {
        APIResponse response = api.as(outsider).post("/tasks/" + taskId + "/comments", Map.of("content", "Outsider was here"));

        assertEquals(1, db.commentsOf(taskId).size(), "the outsider's comment was saved");
        assertEquals(403, response.status());
    }

    @Test
    @DisplayName("SEC-06: An outsider cannot delete another project's task through their own project's URL [B1]")
    void outsiderCannotDeleteTaskThroughOwnProject() {
        long outsiderProjectId = api.as(outsider).createProject(TestData.newProjectName(), null).get("id").asLong();

        APIResponse response = api.as(outsider).delete("/projects/" + outsiderProjectId + "/tasks/" + taskId);

        assertTrue(db.taskById(taskId).isPresent(), "the owner's task was deleted by an outsider");
        assertTrue(response.status() == 403 || response.status() == 404, "expected 403 or 404 but got " + response.status());
    }

    @Test
    @DisplayName("SEC-07: An outsider cannot edit another project's task or add tasks to it")
    void outsiderCannotWriteTasks() {
        long outsiderProjectId = api.as(outsider).createProject(TestData.newProjectName(), null).get("id").asLong();

        APIResponse edit = api.as(outsider).put("/projects/" + projectId + "/tasks/" + taskId, Map.of("title", "Hijacked"));
        APIResponse editThroughOwnProject = api.as(outsider).put(
                "/projects/" + outsiderProjectId + "/tasks/" + taskId, Map.of("title", "Hijacked"));
        APIResponse create = api.as(outsider).post("/projects/" + projectId + "/tasks", Map.of("title", "Planted task"));

        assertEquals(403, edit.status());
        assertTrue(editThroughOwnProject.status() == 403 || editThroughOwnProject.status() == 404,
                "expected 403 or 404 but got " + editThroughOwnProject.status());
        assertEquals(403, create.status());
        assertEquals(taskTitle, db.taskById(taskId).orElseThrow().get("title"));
        assertEquals(1, db.count("SELECT COUNT(*) FROM tasks WHERE project_id = ?", projectId));
    }
}
