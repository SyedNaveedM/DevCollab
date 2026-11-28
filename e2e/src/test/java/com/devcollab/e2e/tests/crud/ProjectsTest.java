package com.devcollab.e2e.tests.crud;

import com.devcollab.e2e.pages.DashboardPage;
import com.devcollab.e2e.pages.ProjectPage;
import com.devcollab.e2e.pages.Sidebar;
import com.devcollab.e2e.support.BaseTest;
import com.devcollab.e2e.support.TestData;
import com.devcollab.e2e.support.TestUser;
import com.fasterxml.jackson.databind.JsonNode;
import com.microsoft.playwright.APIResponse;
import com.microsoft.playwright.Locator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

@Tag("crud")
class ProjectsTest extends BaseTest {

    @Test
    @Tag("smoke")
    @DisplayName("PRJ-01: Creating a project in the modal shows it everywhere and stores it with an owner and an activity entry [B16]")
    void createProject() {
        TestUser user = registerUser();
        openLoggedInAs(user);
        DashboardPage dashboard = new DashboardPage(page).open();
        String name = TestData.newProjectName();

        dashboard.createProject(name, "Built by an end-to-end test");

        assertThat(toast("Project created!")).isVisible();
        assertThat(dashboard.projectModal).isHidden();
        assertThat(dashboard.projectCards).hasCount(1);
        assertThat(dashboard.projectCards.first()).containsText(name);
        assertThat(dashboard.stat("Total Projects")).hasText("1");

        Map<String, Object> project = db.one("SELECT * FROM projects WHERE name = ?", name).orElseThrow();
        long projectId = (Long) project.get("id");
        assertEquals("Built by an end-to-end test", project.get("description"));
        assertEquals("ACTIVE", project.get("status"));
        assertEquals(user.id(), project.get("owner_id"));
        assertThat(new Sidebar(page).projectLink(projectId)).containsText(name);

        List<Map<String, Object>> members = db.membersOf(projectId);
        assertEquals(1, members.size());
        assertEquals("OWNER", members.get(0).get("role"));
        assertEquals(user.id(), members.get(0).get("user_id"));

        // Usually fails: the asynchronous log insert runs before the project row is committed (B16).
        String createdLog = "SELECT COUNT(*) FROM activity_logs WHERE project_id = ? AND action = 'CREATED' AND entity_type = 'PROJECT'";
        assertEquals(1, db.awaitCount(1, createdLog, projectId));
    }

    @Test
    @DisplayName("PRJ-02: Cancelling the new project modal creates nothing")
    void cancelCreateProject() {
        openLoggedInAs(registerUser());
        DashboardPage dashboard = new DashboardPage(page).open();
        String name = TestData.newProjectName();

        dashboard.newProjectButton.click();
        dashboard.projectNameInput.fill(name);
        dashboard.cancelButton.click();

        assertThat(dashboard.projectModal).isHidden();
        assertThat(dashboard.emptyState).isVisible();
        assertEquals(0, db.count("SELECT COUNT(*) FROM projects WHERE name = ?", name));
    }

    @Test
    @DisplayName("PRJ-03: A new project card shows 0/0 tasks and 0%")
    void newProjectHasNoProgress() {
        TestUser user = registerUser();
        long projectId = api.as(user).createProject(TestData.newProjectName(), null).get("id").asLong();
        openLoggedInAs(user);

        Locator card = new DashboardPage(page).open().projectCard(projectId);

        assertThat(card).containsText("0/0 tasks");
        assertThat(card).containsText("0%");
        assertThat(card).containsText("No description");
    }

    @Test
    @DisplayName("PRJ-04: Projects are listed newest first and the sidebar shows at most 8")
    void projectsNewestFirstAndSidebarLimit() {
        TestUser user = registerUser();
        List<String> names = new ArrayList<>();
        for (int i = 1; i <= 9; i++) {
            String name = "P" + i + " " + TestData.uniqueId();
            api.as(user).createProject(name, null);
            names.add(0, name);
        }
        openLoggedInAs(user);

        DashboardPage dashboard = new DashboardPage(page).open();

        assertThat(dashboard.projectCards).hasCount(9);
        for (int i = 0; i < names.size(); i++) {
            assertThat(dashboard.projectCards.nth(i)).containsText(names.get(i));
        }
        Sidebar sidebar = new Sidebar(page);
        assertThat(sidebar.projectLinks).hasCount(8);
        assertThat(sidebar.projectLinks.first()).containsText(names.get(0));
        assertThat(sidebar.projectLinks.last()).containsText(names.get(7));
    }

    @Test
    @DisplayName("PRJ-05: A project updated through the API shows its new name and status after reload")
    void updateProject() {
        TestUser user = registerUser();
        long projectId = api.as(user).createProject(TestData.newProjectName(), "Old description").get("id").asLong();
        String newName = TestData.newProjectName();

        APIResponse response = api.as(user).put("/projects/" + projectId,
                Map.of("name", newName, "description", "New description", "status", "COMPLETED"));

        assertEquals(200, response.status());
        Map<String, Object> row = db.projectById(projectId).orElseThrow();
        assertEquals(newName, row.get("name"));
        assertEquals("New description", row.get("description"));
        assertEquals("COMPLETED", row.get("status"));
        String updatedLog = "SELECT COUNT(*) FROM activity_logs WHERE project_id = ? AND action = 'UPDATED'";
        assertEquals(1, db.awaitCount(1, updatedLog, projectId));

        openLoggedInAs(user);
        ProjectPage project = new ProjectPage(page).open(projectId);
        assertThat(project.title).hasText(newName);
        assertThat(project.statusBadge).hasText("COMPLETED");
        assertThat(page.getByText("New description")).isVisible();
    }

    @Test
    @DisplayName("PRJ-06: Deleting a project removes its tasks, comments, members and activity")
    void deleteProject() {
        TestUser owner = registerUser();
        TestUser member = registerUser();
        long projectId = api.as(owner).createProject(TestData.newProjectName(), null).get("id").asLong();
        api.as(owner).invite(projectId, member.email());
        JsonNode task = api.as(owner).createTask(projectId, Map.of("title", TestData.newTaskTitle()));
        long taskId = task.get("id").asLong();
        api.as(member).addComment(taskId, "A comment that should be deleted");
        // Wait for the asynchronous activity rows (member invited, task created) so none arrive after the delete.
        db.awaitCount(2, "SELECT COUNT(*) FROM activity_logs WHERE project_id = ?", projectId);

        APIResponse response = api.as(owner).delete("/projects/" + projectId);

        assertEquals(204, response.status());
        assertEquals(0, db.count("SELECT COUNT(*) FROM projects WHERE id = ?", projectId));
        assertEquals(0, db.count("SELECT COUNT(*) FROM tasks WHERE project_id = ?", projectId));
        assertEquals(0, db.count("SELECT COUNT(*) FROM comments WHERE task_id = ?", taskId));
        assertEquals(0, db.count("SELECT COUNT(*) FROM project_members WHERE project_id = ?", projectId));
        assertEquals(0, db.count("SELECT COUNT(*) FROM activity_logs WHERE project_id = ?", projectId));

        openLoggedInAs(owner);
        DashboardPage dashboard = new DashboardPage(page).open();
        assertThat(dashboard.emptyState).isVisible();
        assertThat(dashboard.projectCard(projectId)).hasCount(0);
    }
}
