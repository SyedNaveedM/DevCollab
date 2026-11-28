package com.devcollab.e2e.tests.crud;

import com.devcollab.e2e.pages.KanbanBoard;
import com.devcollab.e2e.pages.ProjectPage;
import com.devcollab.e2e.pages.TaskModal;
import com.devcollab.e2e.support.BaseTest;
import com.devcollab.e2e.support.TestData;
import com.devcollab.e2e.support.TestUser;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

@Tag("crud")
class ActivityTest extends BaseTest {

    // The project's own CREATED entry is left out because it is usually lost (B16).
    private static final String PROJECT_LOG =
            "SELECT COUNT(*) FROM activity_logs WHERE project_id = ? AND NOT (entity_type = 'PROJECT' AND action = 'CREATED')";

    @Test
    @DisplayName("ACT-01: The Activity tab lists task and member changes newest first, with the actor's name")
    void activityNewestFirst() {
        TestUser owner = registerUser();
        TestUser invitee = registerUser();
        long projectId = createProject(owner);
        String title = TestData.newTaskTitle();
        String renamed = TestData.newTaskTitle();

        long taskId = api.as(owner).createTask(projectId, Map.of("title", title)).get("id").asLong();
        awaitLogs(projectId, 1);
        api.as(owner).put("/projects/" + projectId + "/tasks/" + taskId, Map.of("title", renamed));
        awaitLogs(projectId, 2);
        api.as(owner).invite(projectId, invitee.email());
        awaitLogs(projectId, 3);

        openLoggedInAs(owner);
        ProjectPage project = new ProjectPage(page).open(projectId);
        project.openTab("Activity");

        assertThat(project.activityEntries.nth(0)).containsText(owner.name() + " updated project");
        assertThat(project.activityEntries.nth(0)).containsText("(invited " + invitee.email() + ")");
        assertThat(project.activityEntries.nth(1)).containsText(owner.name() + " updated task \"" + renamed + "\"");
        assertThat(project.activityEntries.nth(2)).containsText(owner.name() + " created task \"" + title + "\"");
    }

    @Test
    @DisplayName("ACT-02: Deleting a task is recorded in the activity log [B12]")
    void taskDeletionIsLogged() {
        TestUser owner = registerUser();
        long projectId = createProject(owner);
        String title = TestData.newTaskTitle();
        long taskId = api.as(owner).createTask(projectId, Map.of("title", title)).get("id").asLong();
        awaitLogs(projectId, 1);
        openLoggedInAs(owner);
        ProjectPage project = new ProjectPage(page).open(projectId);
        new KanbanBoard(page).card(title).click();

        new TaskModal(page).deleteAndConfirm();
        assertThat(toast("Task deleted")).isVisible();

        // TaskService.deleteTask never writes an activity entry (B12).
        String deletedLog = "SELECT COUNT(*) FROM activity_logs WHERE entity_id = ? AND entity_type = 'TASK' AND action = 'DELETED'";
        assertEquals(1, db.awaitCount(1, deletedLog, taskId));
        project.openTab("Activity");
        assertThat(project.activityEntries.first()).containsText("deleted task \"" + title + "\"");
    }

    private long createProject(TestUser user) {
        return api.as(user).createProject(TestData.newProjectName(), null).get("id").asLong();
    }

    // Logs are written asynchronously; waiting after each change keeps their timestamps in order.
    private void awaitLogs(long projectId, long expected) {
        assertEquals(expected, db.awaitCount(expected, PROJECT_LOG, projectId));
    }
}
