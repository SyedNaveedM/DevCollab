package com.devcollab.e2e.tests;

import com.devcollab.e2e.pages.DashboardPage;
import com.devcollab.e2e.pages.LoginPage;
import com.devcollab.e2e.pages.RegisterPage;
import com.devcollab.e2e.pages.Sidebar;
import com.devcollab.e2e.support.Api;
import com.devcollab.e2e.support.BaseTest;
import com.devcollab.e2e.support.TestData;
import com.devcollab.e2e.support.TestData.NewUser;
import com.devcollab.e2e.support.TestUser;
import com.microsoft.playwright.APIResponse;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("auth")
class AuthTest extends BaseTest {

    @Test
    @Tag("smoke")
    @DisplayName("AUTH-01: New user registers and lands on an empty dashboard")
    void registerNewUser() {
        NewUser user = TestData.newUser();

        new RegisterPage(page).open().register(user);

        assertThat(page).hasURL(Pattern.compile("/dashboard$"));
        assertThat(toast("Welcome to DevCollab, " + user.name())).isVisible();
        assertThat(new DashboardPage(page).emptyState).isVisible();

        Map<String, Object> row = db.userByEmail(user.email()).orElseThrow();
        assertEquals(user.name(), row.get("name"));
        assertEquals("MEMBER", row.get("role"));
        String storedPassword = (String) row.get("password");
        assertNotEquals(user.password(), storedPassword);
        assertTrue(storedPassword.startsWith("$2a$12$"), "password should be stored as a BCrypt hash");
    }

    @Test
    @DisplayName("AUTH-05: Registering an email that is already taken is rejected")
    void registerDuplicateEmail() {
        NewUser existing = TestData.newUser();
        api.register(existing);

        new RegisterPage(page).open().register(TestData.newUser().withEmail(existing.email()));

        assertThat(toast("Email already registered")).isVisible();
        assertThat(page).hasURL(Pattern.compile("/register$"));
        assertEquals(1, db.count("SELECT COUNT(*) FROM users WHERE email = ?", existing.email()));
    }

    @Test
    @DisplayName("AUTH-06: Registering the same email in different letter case is rejected [B5]")
    void registerDuplicateEmailDifferentCase() {
        NewUser existing = TestData.newUser();
        api.register(existing);

        new RegisterPage(page).open().register(TestData.newUser().withEmail(existing.email().toUpperCase()));

        assertThat(toast("Email already registered")).isVisible();
        assertEquals(1, db.count("SELECT COUNT(*) FROM users WHERE LOWER(email) = LOWER(?)", existing.email()));
    }

    @Test
    @Tag("smoke")
    @DisplayName("AUTH-02: Registered user logs in and is greeted on the dashboard")
    void loginWithValidCredentials() {
        String firstName = "Ada" + TestData.uniqueId();
        NewUser user = TestData.newUser().withName(firstName + " Tester");
        api.register(user);

        new LoginPage(page).open().login(user.email(), user.password());

        assertThat(page).hasURL(Pattern.compile("/dashboard$"));
        assertThat(new DashboardPage(page).greeting).containsText(firstName);
        String auth = savedAuth();
        assertNotNull(auth, "login should be saved in localStorage");
        assertTrue(auth.contains("accessToken") && auth.contains(user.email()));
    }

    @Test
    @DisplayName("AUTH-03: Login with a wrong password is rejected")
    void loginWithWrongPassword() {
        TestUser user = registerUser();

        new LoginPage(page).open().login(user.email(), "WrongPassword1");

        assertThat(toast("Invalid email or password")).isVisible();
        assertThat(page).hasURL(Pattern.compile("/login$"));
        assertNull(savedAuth());
    }

    @Test
    @DisplayName("AUTH-04: Login with an unknown email gives the same error as a wrong password")
    void loginWithUnknownEmail() {
        new LoginPage(page).open().login(TestData.newUser().email(), "Passw0rd!");

        assertThat(toast("Invalid email or password")).isVisible();
        assertThat(page).hasURL(Pattern.compile("/login$"));
        assertNull(savedAuth());
    }

//    @Test
//    @DisplayName("AUTH-10: Seeded demo account logs in with its documented password [B3]")
//    void loginWithSeededDemoAccount() {
//        new LoginPage(page).open().login("alice@devcollab.io", "password123");
//
//        assertThat(page).hasURL(Pattern.compile("/dashboard$"));
//        assertThat(new DashboardPage(page).greeting).containsText("Alice");
//    }

    @Test
    @DisplayName("AUTH-07: Logging out clears the saved login and revokes the refresh token")
    void logout() {
        TestUser user = registerUser();
        new LoginPage(page).open().login(user.email(), user.password());
        assertThat(page).hasURL(Pattern.compile("/dashboard$"));
        String refreshToken = (String) page.evaluate(
                "() => JSON.parse(localStorage.getItem('devcollab_auth')).refreshToken");

        new Sidebar(page).signOut();

        assertThat(page).hasURL(Pattern.compile("/login$"));
        assertNull(savedAuth());
        APIResponse refresh = api.post("/auth/refresh", Map.of("refreshToken", refreshToken));
        assertEquals(400, refresh.status());
        assertTrue(Api.body(refresh).get("message").asText().contains("revoked"));
    }

    @Test
    @DisplayName("AUTH-08: Logged-in user opening the login or register page is sent to the dashboard")
    void loggedInUserIsRedirectedFromAuthPages() {
        openLoggedInAs(registerUser());

        page.navigate("/login");
        assertThat(page).hasURL(Pattern.compile("/dashboard$"));

        page.navigate("/register");
        assertThat(page).hasURL(Pattern.compile("/dashboard$"));
    }

    @Test
    @DisplayName("AUTH-09: Unknown routes redirect to login when logged out and to the dashboard when logged in")
    void unknownRouteRedirects() {
        page.navigate("/no-such-page");
        assertThat(page).hasURL(Pattern.compile("/login$"));

        openLoggedInAs(registerUser());
        page.navigate("/no-such-page");
        assertThat(page).hasURL(Pattern.compile("/dashboard$"));
    }

    @Test
    @DisplayName("AUTH-11: After logging out, the browser Back button does not show the dashboard")
    void backButtonAfterLogout() {
        TestUser user = registerUser();
        DashboardPage dashboard = new DashboardPage(page);
        new LoginPage(page).open().login(user.email(), user.password());
        assertThat(dashboard.greeting).isVisible();

        new Sidebar(page).signOut();
        assertThat(page).hasURL(Pattern.compile("/login$"));

        page.goBack();

        assertThat(page).hasURL(Pattern.compile("/login$"));
        assertThat(dashboard.greeting).isHidden();
    }
}
