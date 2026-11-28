package com.devcollab.e2e.tests;

import com.devcollab.e2e.pages.RegisterPage;
import com.devcollab.e2e.support.Api;
import com.devcollab.e2e.support.BaseTest;
import com.devcollab.e2e.support.TestData;
import com.devcollab.e2e.support.TestData.NewUser;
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
