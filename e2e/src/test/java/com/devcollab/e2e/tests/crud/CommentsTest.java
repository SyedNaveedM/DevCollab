package com.devcollab.e2e.tests.crud;

import com.devcollab.e2e.pages.KanbanBoard;
import com.devcollab.e2e.pages.ProjectPage;
import com.devcollab.e2e.pages.TaskModal;
import com.devcollab.e2e.support.BaseTest;
import com.devcollab.e2e.support.TestData;
import com.devcollab.e2e.support.TestUser;
import com.microsoft.playwright.APIResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

@Tag("crud")
class CommentsTest extends BaseTest {

    @Test
    @Tag("smoke")
    @DisplayName("CMT-01: Posting a comment shows it with its author and stores it")
    void postComment() {
        TestUser user = registerUser();
        long projectId = createProject(user);
        String title = TestData.newTaskTitle();
        long taskId = api.as(user).createTask(projectId, Map.of("title", title)).get("id").asLong();
        TaskModal modal = openTask(user, projectId, title);

        modal.postComment("Looks good to me");

        assertThat(modal.commentsHeading).containsText("Comments (1)");
        assertThat(modal.comments).hasCount(1);
        assertThat(modal.comments.first()).containsText(user.name());
        assertThat(modal.comments.first()).containsText("Looks good to me");
        assertThat(modal.commentInput).hasValue("");

        List<Map<String, Object>> rows = db.commentsOf(taskId);
        assertEquals(1, rows.size());
        assertEquals("Looks good to me", rows.get(0).get("content"));
        assertEquals(user.id(), rows.get(0).get("author_id"));
    }

    @Test
    @DisplayName("CMT-02: Comments are listed oldest first")
    void commentsOldestFirst() {
        TestUser user = registerUser();
        long projectId = createProject(user);
        String title = TestData.newTaskTitle();
        long taskId = api.as(user).createTask(projectId, Map.of("title", title)).get("id").asLong();
        api.as(user).addComment(taskId, "First comment");
        api.as(user).addComment(taskId, "Second comment");
        api.as(user).addComment(taskId, "Third comment");

        TaskModal modal = openTask(user, projectId, title);

        assertThat(modal.commentsHeading).containsText("Comments (3)");
        assertThat(modal.comments.nth(0)).containsText("First comment");
        assertThat(modal.comments.nth(1)).containsText("Second comment");
        assertThat(modal.comments.nth(2)).containsText("Third comment");
    }

    @Test
    @DisplayName("CMT-03: The author can edit and delete their own comment through the API")
    void editAndDeleteOwnComment() {
        TestUser user = registerUser();
        long projectId = createProject(user);
        String title = TestData.newTaskTitle();
        long taskId = api.as(user).createTask(projectId, Map.of("title", title)).get("id").asLong();
        long commentId = api.as(user).addComment(taskId, "Original text").get("id").asLong();
        String path = "/tasks/" + taskId + "/comments/" + commentId;

        APIResponse edit = api.as(user).put(path, Map.of("content", "Edited text"));

        assertEquals(200, edit.status());
        assertEquals("Edited text", db.commentsOf(taskId).get(0).get("content"));
        TaskModal modal = openTask(user, projectId, title);
        assertThat(modal.comments.first()).containsText("Edited text");

        APIResponse delete = api.as(user).delete(path);

        assertEquals(204, delete.status());
        assertEquals(0, db.commentsOf(taskId).size());
        modal = openTask(user, projectId, title);
        assertThat(modal.commentsHeading).containsText("Comments (0)");
        assertThat(modal.comments).hasCount(0);
    }

    private long createProject(TestUser user) {
        return api.as(user).createProject(TestData.newProjectName(), null).get("id").asLong();
    }

    private TaskModal openTask(TestUser user, long projectId, String title) {
        openLoggedInAs(user);
        new ProjectPage(page).open(projectId);
        new KanbanBoard(page).card(title).click();
        return new TaskModal(page);
    }
}
