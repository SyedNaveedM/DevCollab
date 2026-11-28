package com.devcollab.e2e.tests;

import com.devcollab.e2e.pages.DashboardPage;
import com.devcollab.e2e.pages.KanbanBoard;
import com.devcollab.e2e.pages.MembersPanel;
import com.devcollab.e2e.pages.ProjectPage;
import com.devcollab.e2e.pages.RegisterPage;
import com.devcollab.e2e.pages.TaskModal;
import com.devcollab.e2e.support.Api;
import com.devcollab.e2e.support.BaseTest;
import com.devcollab.e2e.support.TestData;
import com.devcollab.e2e.support.TestData.NewUser;
import com.devcollab.e2e.support.TestUser;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Response;
import com.microsoft.playwright.Route;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Bypass testing: get past the page's own checks and make sure the server still rejects bad input.
@Tag("bypass")
class BypassTest extends BaseTest {

    @Test
    @DisplayName("BYP-01: With the register form's HTML checks removed, the server still rejects an empty name and a malformed email")
    void registerWithoutHtmlValidation() {
        RegisterPage register = new RegisterPage(page).open();
        stripHtmlValidation(register.name, register.email, register.password);
        NewUser user = TestData.newUser().withName("").withEmail("not-an-email");

        Response response = waitForApi("POST", "/auth/register", () -> register.register(user));

        assertEquals(400, response.status());
        JsonNode errors = Api.body(response.text()).get("validationErrors");
        assertTrue(errors.has("name") && errors.has("email"), "server should reject both fields: " + errors);
        assertThat(toast("Invalid email format")).isVisible();
        assertThat(page).hasURL(Pattern.compile("/register$"));
        assertFalse(db.userByEmail(user.email()).isPresent());
    }

    @Test
    @DisplayName("BYP-01: With the project form's HTML checks removed, the server still rejects an empty project name")
    void createProjectWithoutHtmlValidation() {
        TestUser user = registerUser();
        openLoggedInAs(user);
        DashboardPage dashboard = new DashboardPage(page).open();
        dashboard.newProjectButton.click();
        stripHtmlValidation(dashboard.projectNameInput);

        Response response = waitForApi("POST", "/projects", dashboard.createProjectButton::click);

        assertEquals(400, response.status());
        // An empty name breaks both the "required" and the length rule; the server reports either one.
        assertTrue(Api.body(response.text()).at("/validationErrors").has("name"));
        assertThat(toast("Failed to create project")).isVisible();
        assertEquals(0, db.count("SELECT COUNT(*) FROM projects WHERE owner_id = ?", user.id()));
    }

    @Test
    @DisplayName("BYP-02: A password shortened to 5 characters after the page's check is rejected by the server")
    void shortPasswordRewrittenInFlight() {
        NewUser user = TestData.newUser();
        rewriteJson("POST", "/auth/register", body -> body.put("password", "Ab1!x"));
        RegisterPage register = new RegisterPage(page).open();

        Response response = waitForApi("POST", "/auth/register", () -> register.register(user));

        assertEquals(400, response.status());
        assertTrue(Api.body(response.text()).at("/validationErrors").has("password"));
        assertThat(toast("Password must be at least 6 characters")).isVisible();
        assertFalse(db.userByEmail(user.email()).isPresent());
    }

    @Test
    @DisplayName("BYP-09: Adding role ADMIN to a registration request does not make the user an admin")
    void registerCannotAssignAdminRole() {
        NewUser user = TestData.newUser();
        List<String> sent = rewriteJson("POST", "/auth/register", body -> body.put("role", "ADMIN"));
        RegisterPage register = new RegisterPage(page).open();

        Response response = waitForApi("POST", "/auth/register", () -> register.register(user));

        assertTrue(sent.get(0).contains("\"role\":\"ADMIN\""), "the request should have carried the role");
        assertEquals(201, response.status());
        assertEquals("MEMBER", Api.body(response.text()).at("/user/role").asText());
        assertEquals("MEMBER", db.userByEmail(user.email()).orElseThrow().get("role"));
    }

    @Test
    @DisplayName("BYP-12: A comment replaced with only spaces after the page's check is rejected by the server")
    void blankCommentRewrittenInFlight() {
        TestUser user = registerUser();
        long projectId = createProject(user);
        String taskTitle = TestData.newTaskTitle();
        long taskId = api.as(user).createTask(projectId, Map.of("title", taskTitle)).get("id").asLong();
        TaskModal modal = openTask(user, projectId, taskTitle);
        rewriteJson("POST", "/tasks/" + taskId + "/comments", body -> body.put("content", "   "));

        Response response = waitForApi("POST", "/tasks/" + taskId + "/comments", () -> modal.postComment("Looks good"));

        assertEquals(400, response.status());
        assertThat(toast("Failed to add comment")).isVisible();
        assertTrue(db.commentsOf(taskId).isEmpty());
    }

    static Stream<Arguments> invalidTaskFields() {
        return Stream.of(
                Arguments.of("status", "FOO"),
                Arguments.of("priority", "X"));
    }

    @ParameterizedTest(name = "BYP-03: A task created with {0} \"{1}\" is rejected with 400 [B4]")
    @MethodSource("invalidTaskFields")
    void createTaskWithInvalidEnum(String field, String value) {
        TestUser user = registerUser();
        long projectId = createProject(user);
        KanbanBoard board = openBoard(user, projectId);
        rewriteJson("POST", "/projects/" + projectId + "/tasks", body -> body.put(field, value));

        Response response = waitForApi("POST", "/projects/" + projectId + "/tasks",
                () -> board.addTask("TODO", TestData.newTaskTitle()));

        assertThat(toast("Failed to create task")).isVisible();
        assertEquals(0, db.count("SELECT COUNT(*) FROM tasks WHERE project_id = ?", projectId));
        assertEquals(400, response.status(), "an unknown " + field + " is a client error, not a server error");
    }

    @Test
    @DisplayName("BYP-04: Updating a project to status \"BOGUS\" is rejected with 400 and changes nothing [B4]")
    void updateProjectWithInvalidStatus() {
        TestUser user = registerUser();
        JsonNode project = api.as(user).createProject(TestData.newProjectName(), null);
        long projectId = project.get("id").asLong();

        APIResponse response = api.as(user).put("/projects/" + projectId,
                Map.of("name", "Renamed " + TestData.uniqueId(), "status", "BOGUS"));

        Map<String, Object> row = db.projectById(projectId).orElseThrow();
        assertEquals(project.get("name").asText(), row.get("name"));
        assertEquals("ACTIVE", row.get("status"));
        assertEquals(400, response.status(), "an unknown status is a client error, not a server error");
    }

    @Test
    @DisplayName("BYP-05: A malformed JSON body sent instead of the new project is rejected with 400 [B4]")
    void createProjectWithMalformedJson() {
        TestUser user = registerUser();
        openLoggedInAs(user);
        DashboardPage dashboard = new DashboardPage(page).open();
        replaceBody("POST", "/projects", "{\"name\": \"Broken");

        Response response = waitForApi("POST", "/projects",
                () -> dashboard.createProject(TestData.newProjectName(), ""));

        assertThat(toast("Failed to create project")).isVisible();
        assertEquals(0, db.count("SELECT COUNT(*) FROM projects WHERE owner_id = ?", user.id()));
        assertEquals(400, response.status(), "unreadable JSON is a client error, not a server error");
    }

    static Stream<String> invalidPagingQueries() {
        return Stream.of("status=foo", "priority=bar", "page=-1", "size=0");
    }

    @ParameterizedTest(name = "BYP-06: Listing tasks with \"{0}\" is rejected with 400 [B4]")
    @MethodSource("invalidPagingQueries")
    void listTasksWithInvalidQuery(String query) {
        TestUser user = registerUser();
        long projectId = createProject(user);

        APIResponse response = api.as(user).get("/projects/" + projectId + "/tasks/paged?" + query);

        assertEquals(400, response.status(), "a bad query parameter is a client error, not a server error");
    }

    @ParameterizedTest(name = "BYP-07: A task with due date \"{0}\" is rejected with 400 [B4]")
    @ValueSource(strings = {"2026-13-45", "tomorrow"})
    void createTaskWithInvalidDueDate(String dueDate) {
        TestUser user = registerUser();
        long projectId = createProject(user);
        KanbanBoard board = openBoard(user, projectId);
        rewriteJson("POST", "/projects/" + projectId + "/tasks", body -> body.put("dueDate", dueDate));

        Response response = waitForApi("POST", "/projects/" + projectId + "/tasks",
                () -> board.addTask("TODO", TestData.newTaskTitle()));

        assertThat(toast("Failed to create task")).isVisible();
        assertEquals(0, db.count("SELECT COUNT(*) FROM tasks WHERE project_id = ?", projectId));
        assertEquals(400, response.status(), "an impossible date is a client error, not a server error");
    }

    @Test
    @DisplayName("BYP-08: A task assigned to a user outside the project is rejected with 400")
    void createTaskAssignedToOutsider() {
        TestUser owner = registerUser();
        TestUser outsider = registerUser();
        long projectId = createProject(owner);

        Response response = addTaskWithAssignee(owner, projectId, outsider.id());

        assertEquals(400, response.status());
        assertEquals("Assignee must be a member of this project", Api.body(response.text()).get("message").asText());
        assertThat(toast("Failed to create task")).isVisible();
        assertEquals(0, db.count("SELECT COUNT(*) FROM tasks WHERE project_id = ?", projectId));
    }

    @Test
    @DisplayName("BYP-08: A task assigned to a user that does not exist is rejected with 404")
    void createTaskAssignedToMissingUser() {
        TestUser owner = registerUser();
        long projectId = createProject(owner);

        Response response = addTaskWithAssignee(owner, projectId, 999_999_999L);

        assertEquals(404, response.status());
        assertThat(toast("Failed to create task")).isVisible();
        assertEquals(0, db.count("SELECT COUNT(*) FROM tasks WHERE project_id = ?", projectId));
    }

    @Test
    @DisplayName("BYP-10: With the invite form's email check removed, a malformed email gets a clean 404 and adds no one")
    void inviteWithoutHtmlValidation() {
        TestUser owner = registerUser();
        long projectId = createProject(owner);
        openLoggedInAs(owner);
        new ProjectPage(page).open(projectId).openTab("Members");
        MembersPanel members = new MembersPanel(page);
        members.inviteMemberButton.click();
        stripHtmlValidation(members.emailInput);
        members.emailInput.fill("not-an-email");

        Response response = waitForApi("POST", "/projects/" + projectId + "/invite", members.inviteButton::click);

        assertEquals(404, response.status());
        assertThat(toast("No user found with email: not-an-email")).isVisible();
        assertEquals(1, db.membersOf(projectId).size());
    }

    @Test
    @DisplayName("BYP-10: An invite request with no email field gets a client error, not a server error")
    void inviteWithoutEmailField() {
        TestUser owner = registerUser();
        long projectId = createProject(owner);

        APIResponse response = api.as(owner).post("/projects/" + projectId + "/invite", Map.of());

        assertTrue(response.status() >= 400 && response.status() < 500, "expected a 4xx but got " + response.status());
        assertEquals(1, db.membersOf(projectId).size());
    }

    @Test
    @DisplayName("BYP-11: A 100 KB comment sent in place of a short one is stored in full")
    void oversizedCommentRewrittenInFlight() {
        TestUser user = registerUser();
        long projectId = createProject(user);
        String taskTitle = TestData.newTaskTitle();
        long taskId = api.as(user).createTask(projectId, Map.of("title", taskTitle)).get("id").asLong();
        TaskModal modal = openTask(user, projectId, taskTitle);
        String longComment = "x".repeat(100_000);
        rewriteJson("POST", "/tasks/" + taskId + "/comments", body -> body.put("content", longComment));

        Response response = waitForApi("POST", "/tasks/" + taskId + "/comments", () -> modal.postComment("Short"));

        assertEquals(201, response.status());
        List<Map<String, Object>> comments = db.commentsOf(taskId);
        assertEquals(1, comments.size());
        assertEquals(longComment.length(), ((String) comments.get(0).get("content")).length());
    }

    private Response addTaskWithAssignee(TestUser owner, long projectId, long assigneeId) {
        KanbanBoard board = openBoard(owner, projectId);
        rewriteJson("POST", "/projects/" + projectId + "/tasks", body -> body.put("assigneeId", assigneeId));
        return waitForApi("POST", "/projects/" + projectId + "/tasks",
                () -> board.addTask("TODO", TestData.newTaskTitle()));
    }

    private long createProject(TestUser user) {
        return api.as(user).createProject(TestData.newProjectName(), null).get("id").asLong();
    }

    private KanbanBoard openBoard(TestUser user, long projectId) {
        openLoggedInAs(user);
        new ProjectPage(page).open(projectId);
        KanbanBoard board = new KanbanBoard(page);
        assertThat(board.column("TODO")).isVisible();
        return board;
    }

    private TaskModal openTask(TestUser user, long projectId, String taskTitle) {
        openLoggedInAs(user);
        new ProjectPage(page).open(projectId);
        new KanbanBoard(page).card(taskTitle).click();
        TaskModal modal = new TaskModal(page);
        assertThat(modal.root).isVisible();
        return modal;
    }

    // Lets the page send its request, then changes the JSON body on the way to the server.
    // Routes belong to the current page, so call this after openLoggedInAs, which replaces it.
    private List<String> rewriteJson(String method, String path, Consumer<ObjectNode> change) {
        List<String> sent = new CopyOnWriteArrayList<>();
        page.route("**/api" + path, route -> {
            if (!route.request().method().equals(method)) {
                route.resume();
                return;
            }
            ObjectNode body = (ObjectNode) Api.body(route.request().postData());
            change.accept(body);
            sent.add(body.toString());
            route.resume(new Route.ResumeOptions().setPostData(body.toString()));
        });
        return sent;
    }

    private void replaceBody(String method, String path, String rawBody) {
        page.route("**/api" + path, route -> {
            if (route.request().method().equals(method)) {
                route.resume(new Route.ResumeOptions().setPostData(rawBody));
            } else {
                route.resume();
            }
        });
    }

    // Removes the attributes the browser validates with, so the form submits whatever is typed.
    private static void stripHtmlValidation(Locator... inputs) {
        for (Locator input : inputs) {
            input.evaluate("""
                    e => {
                      ['required', 'minlength', 'maxlength', 'pattern'].forEach(a => e.removeAttribute(a));
                      if (e.type === 'email') e.type = 'text';
                    }""");
        }
    }
}
