package com.devcollab.e2e.tests;

import com.devcollab.e2e.pages.DashboardPage;
import com.devcollab.e2e.pages.KanbanBoard;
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
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Response;
import com.microsoft.playwright.Route;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import java.util.regex.Pattern;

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
        assertEquals("Project name is required", Api.body(response.text()).at("/validationErrors/name").asText());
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

    private long createProject(TestUser user) {
        return api.as(user).createProject(TestData.newProjectName(), null).get("id").asLong();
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
