package com.devcollab.e2e.tests;

import com.devcollab.e2e.pages.DashboardPage;
import com.devcollab.e2e.pages.LoginPage;
import com.devcollab.e2e.pages.RegisterPage;
import com.devcollab.e2e.support.BaseTest;
import com.devcollab.e2e.support.TestData;
import com.devcollab.e2e.support.TestData.NewUser;
import com.devcollab.e2e.support.TestUser;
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

    @Test
    @DisplayName("AUTH-10: Seeded demo account logs in with its documented password [B3]")
    void loginWithSeededDemoAccount() {
        new LoginPage(page).open().login("alice@devcollab.io", "password123");

        assertThat(page).hasURL(Pattern.compile("/dashboard$"));
        assertThat(new DashboardPage(page).greeting).containsText("Alice");
    }
}
