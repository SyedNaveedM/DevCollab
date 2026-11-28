package com.devcollab.e2e.tests.security;

import com.devcollab.e2e.pages.DashboardPage;
import com.devcollab.e2e.pages.MembersPanel;
import com.devcollab.e2e.pages.ProjectPage;
import com.devcollab.e2e.support.Api;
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

// What a project member may do compared with the owner, and what happens to access when membership changes.
@Tag("security")
class RolesTest extends BaseTest {

    private TestUser owner;
    private TestUser member;
    private long projectId;
    private String projectName;

    @BeforeEach
    void createProjectWithMember() {
        owner = registerUser();
        member = registerUser();
        projectName = TestData.newProjectName();
        projectId = api.as(owner).createProject(projectName, null).get("id").asLong();
        api.as(owner).invite(projectId, member.email());
    }

    @ParameterizedTest(name = "SEC-08: A member who tries to {0} is refused")
    @ValueSource(strings = {"rename the project", "delete the project", "invite a user", "remove a member"})
    void memberCannotDoOwnerActions(String action) {
        TestUser other = registerUser();
        api.as(owner).invite(projectId, other.email());
        Api asMember = api.as(member);

        APIResponse response = switch (action) {
            case "rename the project" -> asMember.put("/projects/" + projectId, Map.of("name", "Taken over"));
            case "delete the project" -> asMember.delete("/projects/" + projectId);
            case "invite a user" -> asMember.post("/projects/" + projectId + "/invite", Map.of("email", registerUser().email()));
            default -> asMember.delete("/projects/" + projectId + "/members/" + other.id());
        };

        assertEquals(403, response.status());
        assertEquals("Only the project owner can perform this action", Api.body(response).get("message").asText());
        assertEquals(projectName, db.projectById(projectId).orElseThrow().get("name"));
        assertEquals(3, db.membersOf(projectId).size());
    }

    @Test
    @DisplayName("SEC-09: Only the owner sees the invite and remove controls on the Members tab")
    void memberDoesNotSeeOwnerControls() {
        MembersPanel members = openMembersTab(owner);
        assertThat(members.inviteMemberButton).isVisible();
        assertThat(members.removeButton(member.email())).isVisible();

        members = openMembersTab(member);
        assertThat(members.row(owner.email())).isVisible();
        assertThat(members.inviteMemberButton).isHidden();
        assertThat(page.getByTitle("Remove member")).hasCount(0);
    }

    @Test
    @DisplayName("SEC-10: A member cannot edit or delete the owner's comment")
    void memberCannotChangeOwnersComment() {
        long taskId = api.as(owner).createTask(projectId, Map.of("title", TestData.newTaskTitle())).get("id").asLong();
        long commentId = api.as(owner).addComment(taskId, "Owner's comment").get("id").asLong();
        String commentPath = "/tasks/" + taskId + "/comments/" + commentId;

        APIResponse edit = api.as(member).put(commentPath, Map.of("content", "Edited by member"));
        APIResponse delete = api.as(member).delete(commentPath);

        assertEquals(403, edit.status());
        assertEquals(403, delete.status());
        assertEquals("Owner's comment", db.commentsOf(taskId).get(0).get("content"));
    }

    @Test
    @DisplayName("SEC-11: The owner cannot remove themselves from their project")
    void ownerCannotBeRemoved() {
        APIResponse response = api.as(owner).delete("/projects/" + projectId + "/members/" + owner.id());

        assertEquals(400, response.status());
        assertEquals("Cannot remove the project owner", Api.body(response).get("message").asText());
        assertTrue(db.membersOf(projectId).stream()
                .anyMatch(m -> m.get("email").equals(owner.email()) && m.get("role").equals("OWNER")));
    }

    @Test
    @DisplayName("SEC-12: A member removed by the owner loses access to the project straight away")
    void removedMemberLosesAccess() {
        MembersPanel members = openMembersTab(owner);
        members.removeAndConfirm(member.email());
        assertThat(members.row(member.email())).hasCount(0);

        assertEquals(403, api.as(member).get("/projects/" + projectId).status());
        openLoggedInAs(member);
        DashboardPage dashboard = new DashboardPage(page).open();
        assertThat(dashboard.emptyState).isVisible();
        assertThat(dashboard.projectCard(projectId)).hasCount(0);
        assertThat(new ProjectPage(page).open(projectId).notFound).isVisible();
    }

    @Test
    @DisplayName("SEC-14: A platform admin can open and edit a project they are not a member of")
    void adminCanAccessAnyProject() {
        TestUser admin = registerUser();
        db.execute("UPDATE users SET role = 'ADMIN' WHERE id = ?", admin.id());

        APIResponse read = api.as(admin).get("/projects/" + projectId);
        APIResponse rename = api.as(admin).put("/projects/" + projectId, Map.of("name", "Renamed by admin"));

        assertEquals(200, read.status());
        assertEquals(200, rename.status());
        assertEquals("Renamed by admin", db.projectById(projectId).orElseThrow().get("name"));
    }

    private MembersPanel openMembersTab(TestUser user) {
        openLoggedInAs(user);
        new ProjectPage(page).open(projectId).openTab("Members");
        MembersPanel members = new MembersPanel(page);
        assertThat(members.peopleCount).isVisible();
        return members;
    }
}
