package com.devcollab.e2e.tests;

import com.devcollab.e2e.pages.DashboardPage;
import com.devcollab.e2e.pages.RegisterPage;
import com.devcollab.e2e.support.Api;
import com.devcollab.e2e.support.BaseTest;
import com.devcollab.e2e.support.TestData;
import com.devcollab.e2e.support.TestData.NewUser;
import com.devcollab.e2e.support.TestUser;
import com.fasterxml.jackson.databind.JsonNode;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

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
