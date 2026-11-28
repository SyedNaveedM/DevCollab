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
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Response;
import com.microsoft.playwright.options.AriaRole;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("validation")
class ValidationTest extends BaseTest {

    @Test
    @DisplayName("VAL-01: Registering with empty fields is blocked by the browser and sends no request")
    void registerWithEmptyFields() {
        RegisterPage register = new RegisterPage(page).open();
        List<String> requests = watchApi("POST", "/auth/register");

        register.createAccountButton.click();

        assertInvalid(register.name);
        assertNoRequestSent(requests);
        assertThat(page).hasURL(Pattern.compile("/register$"));
    }

    @Test
    @DisplayName("VAL-02: Registering with a malformed email is blocked by the browser and sends no request")
    void registerWithMalformedEmail() {
        RegisterPage register = new RegisterPage(page).open();
        List<String> requests = watchApi("POST", "/auth/register");

        register.register(TestData.newUser().withEmail("abc"));

        assertInvalid(register.email);
        assertNoRequestSent(requests);
        assertThat(page).hasURL(Pattern.compile("/register$"));
    }

    @Test
    @DisplayName("VAL-03: A 5-character password is rejected on the page without sending a request")
    void registerWithShortPassword() {
        RegisterPage register = new RegisterPage(page).open();
        List<String> requests = watchApi("POST", "/auth/register");
        NewUser user = TestData.newUser().withPassword("Ab1!x");

        register.register(user);

        assertThat(toast("Password must be at least 6 characters")).isVisible();
        assertNoRequestSent(requests);
        assertFalse(db.userByEmail(user.email()).isPresent());
    }

    static Stream<Arguments> acceptedRegistrations() {
        return Stream.of(
                Arguments.of("a password of exactly 6 characters", "Six Chars", "Ab1!xy"),
                Arguments.of("a name of 2 characters", "Al", "Passw0rd!"),
                Arguments.of("a name of 100 characters", "N".repeat(100), "Passw0rd!"));
    }

    @ParameterizedTest(name = "VAL-04: Registering with {0} is accepted")
    @MethodSource("acceptedRegistrations")
    void registerAtBoundaries(String description, String name, String password) {
        NewUser user = TestData.newUser().withName(name).withPassword(password);

        new RegisterPage(page).open().register(user);

        assertThat(page).hasURL(Pattern.compile("/dashboard$"));
        assertEquals(name, db.userByEmail(user.email()).orElseThrow().get("name"));
    }

    static Stream<Arguments> rejectedNames() {
        return Stream.of(
                Arguments.of("1 character", "A"),
                Arguments.of("101 characters", "N".repeat(101)),
                Arguments.of("only spaces", "   "));
    }

    @ParameterizedTest(name = "VAL-05: Registering with a name of {0} is rejected with a message about the name [B10]")
    @MethodSource("rejectedNames")
    void registerWithInvalidName(String description, String name) {
        RegisterPage register = new RegisterPage(page).open();
        NewUser user = TestData.newUser().withName(name);

        Response response = waitForApi("POST", "/auth/register", () -> register.register(user));

        assertEquals(400, response.status());
        JsonNode body = Api.body(response.text());
        assertTrue(body.at("/validationErrors").has("name"), "server should name the invalid field: " + body);
        assertFalse(db.userByEmail(user.email()).isPresent());
        // The server says which field failed, but the page only shows "Request validation failed" (B10).
        String shown = firstToastText();
        assertTrue(shown.toLowerCase().contains("name"), "error toast should mention the name, but was: " + shown);
    }

    @Test
    @DisplayName("VAL-06: A project with an empty name is blocked by the browser and sends no request")
    void createProjectWithEmptyName() {
        DashboardPage dashboard = openDashboard(registerUser());
        List<String> requests = watchApi("POST", "/projects");

        dashboard.newProjectButton.click();
        dashboard.createProjectButton.click();

        assertInvalid(dashboard.projectNameInput);
        assertNoRequestSent(requests);
        assertThat(dashboard.projectModal).isVisible();
    }

    static Stream<Arguments> rejectedProjects() {
        return Stream.of(
                Arguments.of("a name of 1 character", "A", ""),
                Arguments.of("a name of only spaces", "   ", ""),
                Arguments.of("a name of 201 characters", "N".repeat(201), ""),
                Arguments.of("a description of 2001 characters", "Valid name", "D".repeat(2001)));
    }

    @ParameterizedTest(name = "VAL-06: A project with {0} is rejected and the modal keeps the input")
    @MethodSource("rejectedProjects")
    void createProjectRejected(String description, String name, String projectDescription) {
        TestUser user = registerUser();
        DashboardPage dashboard = openDashboard(user);

        Response response = waitForApi("POST", "/projects",
                () -> dashboard.createProject(name, projectDescription));

        assertEquals(400, response.status());
        assertThat(toast("Failed to create project")).isVisible();
        assertThat(dashboard.projectModal).isVisible();
        assertThat(dashboard.projectNameInput).hasValue(name);
        assertEquals(0, db.count("SELECT COUNT(*) FROM projects WHERE owner_id = ?", user.id()));
    }

    static Stream<Arguments> acceptedProjects() {
        return Stream.of(
                Arguments.of("a name of 2 characters", "Ab", ""),
                Arguments.of("a name of 200 characters", "N".repeat(200), ""),
                Arguments.of("a description of 2000 characters", "Valid name", "D".repeat(2000)));
    }

    @ParameterizedTest(name = "VAL-06: A project with {0} is accepted")
    @MethodSource("acceptedProjects")
    void createProjectAccepted(String description, String name, String projectDescription) {
        TestUser user = registerUser();
        DashboardPage dashboard = openDashboard(user);

        dashboard.createProject(name, projectDescription);

        assertThat(toast("Project created!")).isVisible();
        Map<String, Object> row = db.one("SELECT * FROM projects WHERE owner_id = ?", user.id()).orElseThrow();
        assertEquals(name, row.get("name"));
        assertEquals(projectDescription, row.get("description"));
    }

    static Stream<Arguments> blankTitles() {
        return Stream.of(Arguments.of("empty", ""), Arguments.of("only spaces", "   "));
    }

    @ParameterizedTest(name = "VAL-07: An inline task title that is {0} sends no request")
    @MethodSource("blankTitles")
    void addBlankTaskInline(String description, String title) {
        TestUser user = registerUser();
        long projectId = createProject(user);
        KanbanBoard board = openBoard(user, projectId);
        List<String> requests = watchApi("POST", "/projects/" + projectId + "/tasks");

        board.startAdding("TODO");
        board.newTaskInput.fill(title);
        board.newTaskInput.press("Enter");
        board.column("TODO").getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Add").setExact(true)).click();

        assertNoRequestSent(requests);
        assertThat(board.newTaskInput).isVisible();
        assertEquals(0, db.count("SELECT COUNT(*) FROM tasks WHERE project_id = ?", projectId));
    }

    static Stream<Arguments> rejectedTaskTitles() {
        return Stream.of(Arguments.of("1 character", "A"), Arguments.of("501 characters", "T".repeat(501)));
    }

    @ParameterizedTest(name = "VAL-08: A task title of {0} is rejected and the input keeps the text")
    @MethodSource("rejectedTaskTitles")
    void addTaskWithInvalidTitle(String description, String title) {
        TestUser user = registerUser();
        long projectId = createProject(user);
        KanbanBoard board = openBoard(user, projectId);

        Response response = waitForApi("POST", "/projects/" + projectId + "/tasks", () -> board.addTask("TODO", title));

        assertEquals(400, response.status());
        assertThat(toast("Failed to create task")).isVisible();
        assertThat(board.newTaskInput).hasValue(title);
        assertEquals(0, db.count("SELECT COUNT(*) FROM tasks WHERE project_id = ?", projectId));
    }

    static Stream<Arguments> acceptedTaskTitles() {
        return Stream.of(Arguments.of("2 characters", "Ab"), Arguments.of("500 characters", "T".repeat(500)));
    }

    @ParameterizedTest(name = "VAL-08: A task title of {0} is accepted [B17 for 500]")
    @MethodSource("acceptedTaskTitles")
    void addTaskWithBoundaryTitle(String description, String title) {
        TestUser user = registerUser();
        long projectId = createProject(user);
        KanbanBoard board = openBoard(user, projectId);

        Response response = waitForApi("POST", "/projects/" + projectId + "/tasks", () -> board.addTask("TODO", title));

        // Validation allows 500 characters but tasks.title is varchar(255), so the insert fails with 500 (B17).
        assertEquals(201, response.status());
        assertThat(toast("Task created!")).isVisible();
        assertEquals(title, db.one("SELECT title FROM tasks WHERE project_id = ?", projectId).orElseThrow().get("title"));
    }

    @ParameterizedTest(name = "VAL-09: Saving a task title that is {0} is rejected and the modal stays in edit mode")
    @MethodSource("blankTitles")
    void editTaskToBlankTitle(String description, String title) {
        TestUser user = registerUser();
        long projectId = createProject(user);
        String original = TestData.newTaskTitle();
        long taskId = api.as(user).createTask(projectId, Map.of("title", original)).get("id").asLong();
        KanbanBoard board = openBoard(user, projectId);
        board.card(original).click();
        TaskModal modal = new TaskModal(page);
        modal.editButton.click();
        modal.titleInput.fill(title);

        Response response = waitForApi("PUT", "/projects/" + projectId + "/tasks/" + taskId, modal::save);

        assertEquals(400, response.status());
        assertThat(toast("Failed to update task")).isVisible();
        assertThat(modal.saveButton).isVisible();
        assertEquals(original, db.taskById(taskId).orElseThrow().get("title"));
    }

    @Test
    @DisplayName("VAL-10: The Post button stays disabled for an empty or whitespace-only comment")
    void blankCommentCannotBePosted() {
        TestUser user = registerUser();
        long projectId = createProject(user);
        String title = TestData.newTaskTitle();
        long taskId = api.as(user).createTask(projectId, Map.of("title", title)).get("id").asLong();
        KanbanBoard board = openBoard(user, projectId);
        board.card(title).click();
        TaskModal modal = new TaskModal(page);
        List<String> requests = watchApi("POST", "/tasks/" + taskId + "/comments");

        assertThat(modal.postButton).isDisabled();
        modal.commentInput.fill("   ");
        assertThat(modal.postButton).isDisabled();
        modal.commentInput.press("Enter");

        assertNoRequestSent(requests);
        assertEquals(0, db.commentsOf(taskId).size());
        modal.commentInput.fill("Now there is text");
        assertThat(modal.postButton).isEnabled();
    }

    @Test
    @DisplayName("VAL-11: Inviting a malformed email is blocked by the browser and sends no request")
    void inviteMalformedEmail() {
        TestUser owner = registerUser();
        long projectId = createProject(owner);
        MembersPanel members = openMembers(owner, projectId);
        List<String> requests = watchApi("POST", "/projects/" + projectId + "/invite");

        members.invite("not-an-email");

        assertInvalid(members.emailInput);
        assertNoRequestSent(requests);
        assertEquals(1, db.membersOf(projectId).size());
    }

    @Test
    @DisplayName("VAL-11: Inviting an unknown user, an existing member or yourself shows the server's reason")
    void inviteRejectedByServer() {
        TestUser owner = registerUser();
        TestUser member = registerUser();
        long projectId = createProject(owner);
        api.as(owner).invite(projectId, member.email());
        MembersPanel members = openMembers(owner, projectId);
        String unknown = TestData.newUser().email();

        members.invite(unknown);
        assertThat(toast("No user found with email: " + unknown)).isVisible();

        members.emailInput.fill(member.email());
        members.inviteButton.click();
        assertThat(toast("User is already a member of this project")).isVisible();

        members.emailInput.fill(owner.email());
        Response self = waitForApi("POST", "/projects/" + projectId + "/invite", () -> members.inviteButton.click());
        assertEquals(400, self.status());
        assertEquals("User is already a member of this project", Api.body(self.text()).get("message").asText());

        assertThat(members.peopleCount).hasText("2 people in this project");
        assertEquals(2, db.membersOf(projectId).size());
    }

    @Test
    @DisplayName("VAL-12: Script-like text in every text field is stored as typed, shown as plain text and never runs")
    void scriptTextIsShownAsText() {
        String payload = "<img src=x onerror=alert(1)>";
        List<String> dialogs = new CopyOnWriteArrayList<>();
        page.onDialog(dialog -> {
            dialogs.add(dialog.message());
            dialog.dismiss();
        });
        NewUser user = TestData.newUser().withName(payload);

        new RegisterPage(page).open().register(user);
        DashboardPage dashboard = new DashboardPage(page);
        dashboard.createProject(payload, payload);
        assertThat(dashboard.projectCards.first()).containsText(payload);
        dashboard.projectCards.first().click();

        ProjectPage project = new ProjectPage(page);
        assertThat(project.title).hasText(payload);
        KanbanBoard board = new KanbanBoard(page);
        board.addTask("TODO", payload);
        board.card(payload).click();
        TaskModal modal = new TaskModal(page);
        modal.editButton.click();
        modal.descriptionInput.fill(payload);
        modal.save();
        assertThat(modal.description).hasText(payload);
        modal.postComment(payload);
        assertThat(modal.comments.first()).containsText(payload);
        page.keyboard().press("Escape");
        project.openTab("Members");
        assertThat(new MembersPanel(page).row(user.email())).containsText(payload);

        assertEquals(List.of(), dialogs);
        assertThat(page.locator("img[src='x']")).hasCount(0);
        long userId = (Long) db.userByEmail(user.email()).orElseThrow().get("id");
        assertEquals(payload, db.userByEmail(user.email()).orElseThrow().get("name"));
        Map<String, Object> projectRow = db.one("SELECT * FROM projects WHERE owner_id = ?", userId).orElseThrow();
        assertEquals(payload, projectRow.get("name"));
        Map<String, Object> taskRow = db.one("SELECT * FROM tasks WHERE project_id = ?", projectRow.get("id")).orElseThrow();
        assertEquals(payload, taskRow.get("title"));
        assertEquals(payload, taskRow.get("description"));
        assertEquals(payload, db.commentsOf((Long) taskRow.get("id")).get(0).get("content"));
    }

    @Test
    @DisplayName("VAL-13: Unicode and emoji survive the round trip through the UI, API and database")
    void unicodeRoundTrip() {
        String userName = "Zoë Ñandú 李雷";
        String projectName = "Проект 日本語 🚀";
        String projectDescription = "Ünïcödé — ✓ مرحبا";
        String taskTitle = "Tâche ✓ 任务 🎯";
        String comment = "Emoji 😀👍🏽 and RTL שלום";
        NewUser user = TestData.newUser().withName(userName);

        new RegisterPage(page).open().register(user);
        DashboardPage dashboard = new DashboardPage(page);
        dashboard.createProject(projectName, projectDescription);
        assertThat(toast("Project created!")).isVisible();
        dashboard.projectCards.first().click();
        KanbanBoard board = new KanbanBoard(page);
        board.addTask("TODO", taskTitle);
        board.card(taskTitle).click();
        new TaskModal(page).postComment(comment);
        assertThat(new TaskModal(page).comments.first()).containsText(comment);

        page.reload();
        ProjectPage project = new ProjectPage(page);
        assertThat(project.title).hasText(projectName);
        assertThat(page.getByText(projectDescription)).isVisible();
        board.card(taskTitle).click();
        TaskModal modal = new TaskModal(page);
        assertThat(modal.title).hasText(taskTitle);
        assertThat(modal.comments.first()).containsText(userName);
        assertThat(modal.comments.first()).containsText(comment);

        Map<String, Object> userRow = db.userByEmail(user.email()).orElseThrow();
        assertEquals(userName, userRow.get("name"));
        Map<String, Object> projectRow = db.one("SELECT * FROM projects WHERE owner_id = ?", userRow.get("id")).orElseThrow();
        assertEquals(projectName, projectRow.get("name"));
        assertEquals(projectDescription, projectRow.get("description"));
        Map<String, Object> taskRow = db.one("SELECT * FROM tasks WHERE project_id = ?", projectRow.get("id")).orElseThrow();
        assertEquals(taskTitle, taskRow.get("title"));
        assertEquals(comment, db.commentsOf((Long) taskRow.get("id")).get(0).get("content"));
    }

    private MembersPanel openMembers(TestUser user, long projectId) {
        openLoggedInAs(user);
        new ProjectPage(page).open(projectId).openTab("Members");
        return new MembersPanel(page);
    }

    private DashboardPage openDashboard(TestUser user) {
        openLoggedInAs(user);
        return new DashboardPage(page).open();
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

    // Error toasts vanish after a few seconds, so read the text as soon as one appears.
    private String firstToastText() {
        Locator toast = page.getByRole(AriaRole.STATUS).first();
        assertThat(toast).isVisible();
        return toast.textContent();
    }

    private static void assertInvalid(Locator input) {
        assertEquals(false, input.evaluate("e => e.validity.valid"), "browser should mark the field invalid");
    }

    // A blocked form never sends anything, so give a would-be request a moment to appear before checking.
    private void assertNoRequestSent(List<String> requests) {
        page.waitForTimeout(500);
        assertEquals(List.of(), requests);
    }
}
