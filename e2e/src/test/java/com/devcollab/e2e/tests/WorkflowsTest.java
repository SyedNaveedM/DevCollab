package com.devcollab.e2e.tests;

import com.devcollab.e2e.pages.DashboardPage;
import com.devcollab.e2e.pages.KanbanBoard;
import com.devcollab.e2e.pages.LoginPage;
import com.devcollab.e2e.pages.MembersPanel;
import com.devcollab.e2e.pages.ProjectPage;
import com.devcollab.e2e.pages.RegisterPage;
import com.devcollab.e2e.pages.Sidebar;
import com.devcollab.e2e.pages.TaskModal;
import com.devcollab.e2e.support.BaseTest;
import com.devcollab.e2e.support.Config;
import com.devcollab.e2e.support.TestData;
import com.devcollab.e2e.support.TestData.NewUser;
import com.devcollab.e2e.support.TestUser;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.Page;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Complete user journeys that cross several features, checking the UI and the database at each stage.
@Tag("workflow")
class WorkflowsTest extends BaseTest {

    private static final List<String> COLUMNS_AFTER_TODO = List.of("IN_PROGRESS", "IN_REVIEW", "DONE");

    @Test
    @DisplayName("WF-01: A new user registers, plans a project, finishes every task, and finds it all again after signing back in [B20]")
    void newUserCompletesAProject() {
        NewUser user = TestData.newUser();
        String projectName = TestData.newProjectName();
        List<String> titles = List.of(TestData.newTaskTitle(), TestData.newTaskTitle(), TestData.newTaskTitle());

        // Register and create the first project.
        new RegisterPage(page).open().register(user);
        DashboardPage dashboard = new DashboardPage(page);
        assertThat(dashboard.emptyState).isVisible();
        dashboard.createProject(projectName, "Planned in WF-01");
        assertThat(toast("Project created!")).isVisible();
        long userId = (long) db.userByEmail(user.email()).orElseThrow().get("id");
        long projectId = idOf("SELECT id FROM projects WHERE name = ?", projectName);
        assertEquals(userId, db.projectById(projectId).orElseThrow().get("owner_id"));

        // Add three tasks on the board.
        dashboard.projectCard(projectId).click();
        ProjectPage project = new ProjectPage(page);
        KanbanBoard board = new KanbanBoard(page);
        assertThat(project.title).hasText(projectName);
        for (String title : titles) {
            board.addTask("TODO", title);
            assertThat(board.cardIn("TODO", title)).isVisible();
        }
        assertThat(board.columnCount("TODO")).hasText("3");
        assertThat(project.completion).hasText("0% complete");
        assertEquals(3, db.count("SELECT COUNT(*) FROM tasks WHERE project_id = ? AND status = 'TODO' AND reporter_id = ?",
                projectId, userId));

        // Move every task through the board to Done.
        for (String title : titles) {
            long taskId = idOf("SELECT id FROM tasks WHERE project_id = ? AND title = ?", projectId, title);
            for (String status : COLUMNS_AFTER_TODO) {
                moveTask(board, title, taskId, status);
            }
        }
        assertThat(board.columnCount("DONE")).hasText("3");
        assertThat(project.completion).hasText("100% complete");

        // The dashboard reflects the finished project.
        dashboard.open();
        assertThat(dashboard.stat("Total Tasks")).hasText("3");
        assertThat(dashboard.stat("Completed")).hasText("3");
        assertThat(dashboard.projectCard(projectId)).containsText("3/3 tasks");
        assertThat(dashboard.projectCard(projectId)).containsText("100%");

        // Sign out, sign back in, and everything is still there.
        new Sidebar(page).signOut();
        assertThat(page).hasURL(Pattern.compile("/login$"));
        new LoginPage(page).login(user.email(), user.password());
        assertThat(dashboard.projectCard(projectId)).containsText("3/3 tasks");
        dashboard.projectCard(projectId).click();
        for (String title : titles) {
            assertThat(board.cardIn("DONE", title)).isVisible();
        }
        assertEquals(3, db.count("SELECT COUNT(*) FROM tasks WHERE project_id = ? AND status = 'DONE'", projectId));
    }

    @Test
    @DisplayName("WF-02: An owner invites a teammate, they collaborate on a task, and the teammate loses access once removed")
    void teamCollaboratesUntilMemberIsRemoved() {
        NewUser owner = TestData.newUser();
        NewUser member = TestData.newUser();
        String projectName = TestData.newProjectName();
        String taskTitle = TestData.newTaskTitle();
        String comment = "Picked this up, " + TestData.uniqueId();

        try (BrowserContext memberContext = browser.newContext(new Browser.NewContextOptions().setBaseURL(Config.BASE_URL))) {
            Page memberPage = memberContext.newPage();

            // Both people sign up, each in their own browser session.
            new RegisterPage(page).open().register(owner);
            new RegisterPage(memberPage).open().register(member);
            assertThat(new DashboardPage(memberPage).emptyState).isVisible();
            long memberId = (long) db.userByEmail(member.email()).orElseThrow().get("id");

            // The owner creates a project and invites the teammate.
            DashboardPage ownerDashboard = new DashboardPage(page);
            ownerDashboard.createProject(projectName, "Shared in WF-02");
            assertThat(toast("Project created!")).isVisible();
            long projectId = idOf("SELECT id FROM projects WHERE name = ?", projectName);
            ProjectPage ownerProject = new ProjectPage(page).open(projectId);
            ownerProject.openTab("Members");
            MembersPanel members = new MembersPanel(page);
            members.invite(member.email());
            assertThat(toast("Member invited!")).isVisible();
            assertThat(members.peopleCount).containsText("2 people");
            assertTrue(db.membersOf(projectId).stream()
                    .anyMatch(m -> m.get("email").equals(member.email()) && m.get("role").equals("MEMBER")));

            // The teammate finds the project, adds a task and comments on it.
            DashboardPage memberDashboard = new DashboardPage(memberPage).open();
            memberDashboard.projectCard(projectId).click();
            KanbanBoard memberBoard = new KanbanBoard(memberPage);
            memberBoard.addTask("TODO", taskTitle);
            memberBoard.card(taskTitle).click();
            TaskModal memberModal = new TaskModal(memberPage);
            memberModal.postComment(comment);
            assertThat(memberModal.comments.filter(new com.microsoft.playwright.Locator.FilterOptions()
                    .setHasText(comment))).isVisible();
            long taskId = idOf("SELECT id FROM tasks WHERE project_id = ? AND title = ?", projectId, taskTitle);
            assertEquals(memberId, db.taskById(taskId).orElseThrow().get("reporter_id"));
            assertEquals(memberId, db.commentsOf(taskId).get(0).get("author_id"));

            // The owner sees the teammate's work.
            ownerProject.open(projectId);
            KanbanBoard ownerBoard = new KanbanBoard(page);
            ownerBoard.card(taskTitle).click();
            TaskModal ownerModal = new TaskModal(page);
            assertThat(ownerModal.comments.first()).containsText(member.name());
            assertThat(ownerModal.comments.first()).containsText(comment);
            page.keyboard().press("Escape");
            assertThat(ownerModal.root).isHidden();

            // The owner removes the teammate, who is locked out straight away.
            ownerProject.openTab("Members");
            members.removeAndConfirm(member.email());
            assertThat(members.row(member.email())).hasCount(0);
            assertEquals(1, db.membersOf(projectId).size());

            assertThat(new ProjectPage(memberPage).open(projectId).notFound).isVisible();
            memberDashboard.open();
            assertThat(memberDashboard.projectCard(projectId)).hasCount(0);
            String memberToken = (String) memberPage.evaluate(
                    "() => JSON.parse(localStorage.getItem('devcollab_auth')).accessToken");
            assertEquals(403, api.withToken(memberToken).get("/projects/" + projectId + "/tasks").status());
        }
    }

    @Test
    @DisplayName("WF-03: A task is created, edited, discussed, moved to Done and deleted, and the activity log records each step")
    void taskLifeCycleIsRecorded() {
        TestUser user = registerUser();
        long projectId = api.as(user).createProject(TestData.newProjectName(), null).get("id").asLong();
        String title = TestData.newTaskTitle();
        String renamed = "Renamed " + title;
        openLoggedInAs(user);
        ProjectPage project = new ProjectPage(page).open(projectId);
        KanbanBoard board = new KanbanBoard(page);
        TaskModal modal = new TaskModal(page);

        // Create.
        board.addTask("TODO", title);
        assertThat(board.cardIn("TODO", title)).isVisible();
        long taskId = idOf("SELECT id FROM tasks WHERE project_id = ? AND title = ?", projectId, title);

        // Edit the title and priority.
        board.card(title).click();
        modal.editButton.click();
        modal.titleInput.fill(renamed);
        modal.chooseOption("HIGH");
        modal.save();
        assertThat(modal.title).hasText(renamed);
        assertThat(modal.field("Priority")).containsText("HIGH");
        Map<String, Object> edited = db.taskById(taskId).orElseThrow();
        assertEquals(renamed, edited.get("title"));
        assertEquals("HIGH", edited.get("priority"));

        // Discuss.
        modal.postComment("Ready for review once it is in progress");
        assertThat(modal.commentsHeading).hasText("Comments (1)");
        assertEquals(1, db.commentsOf(taskId).size());
        page.keyboard().press("Escape");
        assertThat(modal.root).isHidden();

        // Move through every column.
        for (String status : COLUMNS_AFTER_TODO) {
            moveTask(board, renamed, taskId, status);
        }
        assertThat(project.completion).hasText("100% complete");

        // Delete, which also removes the comment.
        board.card(renamed).click();
        modal.deleteAndConfirm();
        assertThat(toast("Task deleted")).isVisible();
        assertThat(board.card(renamed)).hasCount(0);
        assertFalse(db.taskById(taskId).isPresent());
        assertTrue(db.commentsOf(taskId).isEmpty());

        // The activity log has every step in order, and the Activity tab shows the newest first.
        List<Object> actions = db.query("SELECT action FROM activity_logs WHERE entity_type = 'TASK' AND entity_id = ? ORDER BY id",
                taskId).stream().map(row -> row.get("action")).toList();
        assertEquals(List.of("CREATED", "UPDATED", "UPDATED", "UPDATED", "UPDATED", "DELETED"), actions);
        project.openTab("Activity");
        assertThat(project.activityEntries.first()).containsText(user.name() + " deleted task \"" + renamed + "\"");
        assertThat(project.activityEntries.nth(1)).containsText(user.name() + " updated task \"" + renamed + "\"");
    }

    // Drags the card and waits until both the board and the database show the new column. While the drop animates,
    // the drag overlay is a second copy of the card, so wait for it to go before the next drag.
    private void moveTask(KanbanBoard board, String title, long taskId, String status) {
        board.dragCard(title, board.column(status));
        assertThat(board.cardIn(status, title)).isVisible();
        assertThat(board.card(title)).hasCount(1);
        assertEquals(1, db.awaitCount(1, "SELECT COUNT(*) FROM tasks WHERE id = ? AND status = ?", taskId, status),
                title + " should be saved as " + status);
    }

    private long idOf(String sql, Object... params) {
        return ((Number) db.one(sql, params).orElseThrow().get("id")).longValue();
    }
}
