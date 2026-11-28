package com.devcollab.e2e.tests.crud;

import com.devcollab.e2e.pages.DashboardPage;
import com.devcollab.e2e.pages.KanbanBoard;
import com.devcollab.e2e.pages.ProjectPage;
import com.devcollab.e2e.pages.TaskModal;
import com.devcollab.e2e.support.BaseTest;
import com.devcollab.e2e.support.TestData;
import com.devcollab.e2e.support.TestUser;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Locator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

@Tag("crud")
class TasksTest extends BaseTest {

    @Test
    @Tag("smoke")
    @DisplayName("TSK-01: Adding a task inline in To Do with Enter stores it as TODO, MEDIUM, reported by the user")
    void addTaskWithEnter() {
        TestUser user = registerUser();
        long projectId = createProject(user);
        KanbanBoard board = openBoard(user, projectId);
        String title = TestData.newTaskTitle();

        board.addTask("TODO", title);

        assertThat(toast("Task created!")).isVisible();
        assertThat(board.newTaskInput).isHidden();
        assertThat(board.cardIn("TODO", title)).isVisible();
        assertThat(board.columnCount("TODO")).hasText("1");

        Map<String, Object> task = taskByTitle(title);
        assertEquals(projectId, task.get("project_id"));
        assertEquals("TODO", task.get("status"));
        assertEquals("MEDIUM", task.get("priority"));
        assertEquals(user.id(), task.get("reporter_id"));
    }

    @Test
    @DisplayName("TSK-02: Adding a task in In Progress with the Add button stores it as IN_PROGRESS")
    void addTaskWithButton() {
        TestUser user = registerUser();
        long projectId = createProject(user);
        KanbanBoard board = openBoard(user, projectId);
        String title = TestData.newTaskTitle();

        board.addTaskWithButton("IN_PROGRESS", title);

        assertThat(board.cardIn("IN_PROGRESS", title)).isVisible();
        assertThat(board.columnCount("TODO")).hasText("0");
        assertEquals("IN_PROGRESS", taskByTitle(title).get("status"));
    }

    @Test
    @DisplayName("TSK-03: Pressing Escape in the inline input cancels without creating a task")
    void escapeCancelsInlineAdd() {
        TestUser user = registerUser();
        long projectId = createProject(user);
        KanbanBoard board = openBoard(user, projectId);
        String title = TestData.newTaskTitle();

        board.startAdding("TODO");
        board.newTaskInput.fill(title);
        board.newTaskInput.press("Escape");

        assertThat(board.newTaskInput).isHidden();
        assertThat(board.card(title)).hasCount(0);
        assertEquals(0, db.count("SELECT COUNT(*) FROM tasks WHERE project_id = ?", projectId));
    }

    @Test
    @DisplayName("TSK-04: The task modal shows the task's details and a placeholder for a missing description")
    void taskModalShowsDetails() {
        TestUser user = registerUser();
        long projectId = createProject(user);
        String title = TestData.newTaskTitle();
        api.as(user).createTask(projectId, Map.of("title", title, "priority", "HIGH"));
        KanbanBoard board = openBoard(user, projectId);

        board.card(title).click();

        TaskModal modal = new TaskModal(page);
        assertThat(modal.title).hasText(title);
        assertThat(modal.field("Status")).containsText("TODO");
        assertThat(modal.field("Priority")).containsText("HIGH");
        assertThat(modal.field("Created")).isVisible();
        assertThat(modal.description).hasText("No description provided");
        assertThat(modal.commentsHeading).containsText("Comments (0)");
    }

    @Test
    @DisplayName("TSK-05: Editing a task saves it to the database, moves its card and refreshes the modal [B7]")
    void editTask() {
        TestUser user = registerUser();
        long projectId = createProject(user);
        String title = TestData.newTaskTitle();
        long taskId = api.as(user).createTask(projectId, Map.of("title", title)).get("id").asLong();
        KanbanBoard board = openBoard(user, projectId);
        String newTitle = TestData.newTaskTitle();

        board.card(title).click();
        TaskModal modal = new TaskModal(page);
        modal.editButton.click();
        modal.titleInput.fill(newTitle);
        modal.descriptionInput.fill("Edited description");
        modal.chooseOption("IN REVIEW");
        modal.chooseOption("HIGH");
        modal.save();

        assertThat(modal.editButton).isVisible();
        assertThat(board.cardIn("IN_REVIEW", newTitle)).isVisible();
        Map<String, Object> task = db.taskById(taskId).orElseThrow();
        assertEquals(newTitle, task.get("title"));
        assertEquals("Edited description", task.get("description"));
        assertEquals("IN_REVIEW", task.get("status"));
        assertEquals("HIGH", task.get("priority"));
        String updatedLog = "SELECT COUNT(*) FROM activity_logs WHERE entity_id = ? AND entity_type = 'TASK' AND action = 'UPDATED'";
        assertEquals(1, db.awaitCount(1, updatedLog, taskId));

        // The modal keeps showing the task as it was when opened (B7).
        assertThat(modal.title).hasText(newTitle);
        assertThat(modal.field("Status")).containsText("IN REVIEW");
    }

    @Test
    @DisplayName("TSK-06: Deleting a task asks for confirmation; dismissing keeps it, accepting removes it and its comments")
    void deleteTask() {
        TestUser user = registerUser();
        long projectId = createProject(user);
        String title = TestData.newTaskTitle();
        long taskId = api.as(user).createTask(projectId, Map.of("title", title)).get("id").asLong();
        api.as(user).addComment(taskId, "This comment goes with the task");
        KanbanBoard board = openBoard(user, projectId);
        board.card(title).click();
        TaskModal modal = new TaskModal(page);

        modal.deleteAndDismiss();

        assertThat(modal.root).isVisible();
        assertEquals(1, db.count("SELECT COUNT(*) FROM tasks WHERE id = ?", taskId));

        modal.deleteAndConfirm();

        assertThat(toast("Task deleted")).isVisible();
        assertThat(modal.root).isHidden();
        assertThat(board.card(title)).hasCount(0);
        assertEquals(0, db.count("SELECT COUNT(*) FROM tasks WHERE id = ?", taskId));
        assertEquals(0, db.count("SELECT COUNT(*) FROM comments WHERE task_id = ?", taskId));
    }

    @Test
    @DisplayName("TSK-07: Dragging a task onto a card in another column changes its status")
    void dragTaskOntoCardInAnotherColumn() {
        TestUser user = registerUser();
        long projectId = createProject(user);
        String moving = TestData.newTaskTitle();
        String target = TestData.newTaskTitle();
        long taskId = api.as(user).createTask(projectId, Map.of("title", moving)).get("id").asLong();
        api.as(user).createTask(projectId, Map.of("title", target, "status", "IN_PROGRESS"));
        KanbanBoard board = openBoard(user, projectId);

        board.dragCard(moving, board.card(target));

        assertThat(board.cardIn("IN_PROGRESS", moving)).isVisible();
        assertThat(board.columnCount("TODO")).hasText("0");
        assertEquals(1, db.awaitCount(1, "SELECT COUNT(*) FROM tasks WHERE id = ? AND status = 'IN_PROGRESS'", taskId));
    }

    @Test
    @DisplayName("TSK-08: Dragging a task into an empty column moves it there [B6]")
    void dragTaskIntoEmptyColumn() {
        TestUser user = registerUser();
        long projectId = createProject(user);
        String title = TestData.newTaskTitle();
        long taskId = api.as(user).createTask(projectId, Map.of("title", title)).get("id").asLong();
        KanbanBoard board = openBoard(user, projectId);

        board.dragCard(title, board.column("DONE"));

        // Columns are not registered as drop targets, so the card snaps back (B6).
        assertThat(board.cardIn("DONE", title)).isVisible();
        assertEquals(1, db.awaitCount(1, "SELECT COUNT(*) FROM tasks WHERE id = ? AND status = 'DONE'", taskId));
    }

    @Test
    @DisplayName("TSK-09: Moving a task to Done updates the project's completion and the dashboard's Completed count")
    void movingToDoneUpdatesProgress() {
        TestUser user = registerUser();
        long projectId = createProject(user);
        String moving = TestData.newTaskTitle();
        String done = TestData.newTaskTitle();
        api.as(user).createTask(projectId, Map.of("title", moving));
        api.as(user).createTask(projectId, Map.of("title", TestData.newTaskTitle()));
        api.as(user).createTask(projectId, Map.of("title", done, "status", "DONE"));
        KanbanBoard board = openBoard(user, projectId);
        ProjectPage project = new ProjectPage(page);
        assertThat(project.completion).hasText("33% complete");

        board.dragCard(moving, board.card(done));

        assertThat(board.cardIn("DONE", moving)).isVisible();
        assertThat(project.completion).hasText("67% complete");

        DashboardPage dashboard = new DashboardPage(page).open();
        assertThat(dashboard.stat("Completed")).hasText("2");
        assertThat(dashboard.stat("Total Tasks")).hasText("3");
        assertThat(dashboard.projectCard(projectId)).containsText("2/3 tasks");
        assertThat(dashboard.projectCard(projectId)).containsText("67%");
    }

    @Test
    @DisplayName("TSK-10: The list view shows Unassigned and no due date, and clicking a row opens the task")
    void listView() {
        TestUser user = registerUser();
        long projectId = createProject(user);
        String title = TestData.newTaskTitle();
        api.as(user).createTask(projectId, Map.of("title", title, "description", "Shown under the title"));
        openLoggedInAs(user);
        ProjectPage project = new ProjectPage(page).open(projectId);

        project.openTab("Tasks");

        Locator row = project.listRow(title);
        assertThat(row).containsText("Shown under the title");
        assertThat(row).containsText("TODO");
        assertThat(row).containsText("MEDIUM");
        assertThat(row).containsText("Unassigned");
        assertThat(row).containsText("—");

        row.click();
        assertThat(new TaskModal(page).title).hasText(title);
    }

    @Test
    @DisplayName("TSK-11: The task modal closes with Escape, the X button and a click on the backdrop")
    void closeTaskModal() {
        TestUser user = registerUser();
        long projectId = createProject(user);
        String title = TestData.newTaskTitle();
        api.as(user).createTask(projectId, Map.of("title", title));
        KanbanBoard board = openBoard(user, projectId);
        TaskModal modal = new TaskModal(page);

        board.card(title).click();
        assertThat(modal.root).isVisible();
        page.keyboard().press("Escape");
        assertThat(modal.root).isHidden();

        board.card(title).click();
        modal.closeButton.click();
        assertThat(modal.root).isHidden();

        board.card(title).click();
        modal.clickBackdrop();
        assertThat(modal.root).isHidden();
    }

    @Test
    @DisplayName("TSK-12: An assignee and due date set through the API show on the card, the list and the modal in a US time zone [B14]")
    void assigneeAndDueDateAreShown() {
        TestUser owner = registerUser();
        TestUser assignee = registerUser();
        long projectId = createProject(owner);
        api.as(owner).invite(projectId, assignee.email());
        String title = TestData.newTaskTitle();
        api.as(owner).createTask(projectId, Map.of("title", title, "assigneeId", assignee.id(), "dueDate", "2026-03-15"));
        openLoggedInAs(owner, "America/New_York");
        ProjectPage project = new ProjectPage(page).open(projectId);
        KanbanBoard board = new KanbanBoard(page);

        // "yyyy-MM-dd" is parsed as UTC midnight, which is the previous evening in New York (B14).
        Locator card = board.card(title);
        assertThat(card.getByTitle(assignee.name())).isVisible();
        assertThat(card).containsText("Mar 15");

        project.openTab("Tasks");
        Locator row = project.listRow(title);
        assertThat(row).containsText(assignee.name());
        assertThat(row).containsText("3/15/2026");

        row.click();
        TaskModal modal = new TaskModal(page);
        assertThat(modal.field("Assignee")).containsText(assignee.name());
        assertThat(modal.field("Due")).containsText("Mar 15, 2026");
    }

    @Test
    @DisplayName("TSK-13: A task's assignee and due date can be cleared through the API [B11]")
    void clearAssigneeAndDueDate() {
        TestUser owner = registerUser();
        long projectId = createProject(owner);
        String title = TestData.newTaskTitle();
        long taskId = api.as(owner).createTask(projectId,
                Map.of("title", title, "assigneeId", owner.id(), "dueDate", "2026-03-15")).get("id").asLong();
        Map<String, Object> clear = new HashMap<>();
        clear.put("title", title);
        clear.put("assigneeId", null);
        clear.put("dueDate", null);

        APIResponse response = api.as(owner).put("/projects/" + projectId + "/tasks/" + taskId, clear);

        assertEquals(200, response.status());
        Map<String, Object> task = db.taskById(taskId).orElseThrow();
        // Null means "leave unchanged" in the update, so neither field can ever be cleared (B11).
        assertNull(task.get("assignee_id"), "assignee should be cleared");
        assertNull(task.get("due_date"), "due date should be cleared");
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

    private Map<String, Object> taskByTitle(String title) {
        Map<String, Object> task = db.one("SELECT * FROM tasks WHERE title = ?", title).orElse(null);
        assertNotNull(task, "task should be stored: " + title);
        return task;
    }
}
