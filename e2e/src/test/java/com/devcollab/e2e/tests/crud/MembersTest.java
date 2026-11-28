package com.devcollab.e2e.tests.crud;

import com.devcollab.e2e.pages.DashboardPage;
import com.devcollab.e2e.pages.LoginPage;
import com.devcollab.e2e.pages.MembersPanel;
import com.devcollab.e2e.pages.ProjectPage;
import com.devcollab.e2e.support.BaseTest;
import com.devcollab.e2e.support.TestData;
import com.devcollab.e2e.support.TestUser;
import com.microsoft.playwright.Locator;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;

@Tag("crud")
class MembersTest extends BaseTest {

    @Test
    @Tag("smoke")
    @DisplayName("MEM-01: The owner invites a user, who is listed and stored as a MEMBER")
    void inviteMember() {
        TestUser owner = registerUser();
        TestUser invitee = registerUser();
        long projectId = createProject(owner);
        MembersPanel members = openMembers(owner, projectId);
        assertThat(members.peopleCount).hasText("1 person in this project");

        members.invite(invitee.email());

        assertThat(toast("Member invited!")).isVisible();
        assertThat(members.peopleCount).hasText("2 people in this project");
        assertThat(members.row(invitee.email())).containsText(invitee.name());
        assertThat(members.row(invitee.email())).containsText("Member");

        List<Map<String, Object>> rows = db.membersOf(projectId);
        assertEquals(2, rows.size());
        Map<String, Object> added = rows.stream()
                .filter(row -> invitee.id() == (Long) row.get("user_id")).findFirst().orElseThrow();
        assertEquals("MEMBER", added.get("role"));
    }

    @Test
    @DisplayName("MEM-02: An invited user sees the project after logging in")
    void invitedUserSeesProject() {
        TestUser owner = registerUser();
        TestUser invitee = registerUser();
        String name = TestData.newProjectName();
        long projectId = api.as(owner).createProject(name, null).get("id").asLong();
        api.as(owner).invite(projectId, invitee.email());

        new LoginPage(page).open().login(invitee.email(), invitee.password());

        assertThat(page).hasURL(Pattern.compile("/dashboard$"));
        assertThat(new DashboardPage(page).projectCard(projectId)).containsText(name);
        new DashboardPage(page).projectCard(projectId).click();
        assertThat(new ProjectPage(page).title).hasText(name);
    }

    @Test
    @DisplayName("MEM-03: Removing a member after confirming takes away their access")
    void removeMember() {
        TestUser owner = registerUser();
        TestUser member = registerUser();
        long projectId = createProject(owner);
        api.as(owner).invite(projectId, member.email());
        MembersPanel members = openMembers(owner, projectId);
        assertThat(members.peopleCount).hasText("2 people in this project");

        members.removeAndConfirm(member.email());

        assertThat(toast("Member removed")).isVisible();
        assertThat(members.row(member.email())).hasCount(0);
        assertThat(members.peopleCount).hasText("1 person in this project");
        assertEquals(0, db.count("SELECT COUNT(*) FROM project_members WHERE project_id = ? AND user_id = ?",
                projectId, member.id()));
        assertEquals(403, api.as(member).get("/projects/" + projectId).status());

        openLoggedInAs(member);
        assertThat(new ProjectPage(page).open(projectId).notFound).isVisible();
    }

    @Test
    @DisplayName("MEM-04: The members list marks the current user and shows role badges")
    void youLabelAndRoleBadges() {
        TestUser owner = registerUser();
        TestUser member = registerUser();
        long projectId = createProject(owner);
        api.as(owner).invite(projectId, member.email());

        MembersPanel members = openMembers(owner, projectId);

        Locator ownerRow = members.row(owner.email());
        assertThat(ownerRow).containsText("(you)");
        assertThat(ownerRow).containsText("Owner");
        assertThat(members.removeButton(owner.email())).hasCount(0);

        Locator memberRow = members.row(member.email());
        assertThat(memberRow).not().containsText("(you)");
        assertThat(memberRow).containsText("Member");
        assertThat(members.removeButton(member.email())).isVisible();
    }

    private long createProject(TestUser user) {
        return api.as(user).createProject(TestData.newProjectName(), null).get("id").asLong();
    }

    private MembersPanel openMembers(TestUser user, long projectId) {
        openLoggedInAs(user);
        new ProjectPage(page).open(projectId).openTab("Members");
        return new MembersPanel(page);
    }
}
