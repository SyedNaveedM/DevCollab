package com.devcollab.e2e.tests;

import com.devcollab.e2e.pages.DashboardPage;
import com.devcollab.e2e.pages.LoginPage;
import com.devcollab.e2e.pages.ProjectPage;
import com.devcollab.e2e.pages.Sidebar;
import com.devcollab.e2e.support.BaseTest;
import com.devcollab.e2e.support.TestData;
import com.devcollab.e2e.support.TestUser;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Route;
import com.microsoft.playwright.options.AriaRole;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

// Makes requests fail, hang or come back as server errors, and checks the UI copes and keeps the user's input.
@Tag("network")
class NetworkTest extends BaseTest {

    private static final String BAD_GATEWAY_PAGE =
            "<html><head><title>502 Bad Gateway</title></head><body><center><h1>502 Bad Gateway</h1></center>"
                    + "<hr><center>nginx</center></body></html>";

    @Test
    @DisplayName("NET-01: When the login request cannot reach the server, the page does not blame the password [B9]")
    void loginWhenConnectionFails() {
        TestUser user = registerUser();
        LoginPage login = new LoginPage(page).open();
        onApi("POST", "/auth/login", Route::abort);

        login.login(user.email(), user.password());

        assertLoginFailedCleanly(login);
    }

    @ParameterizedTest(name = "NET-02: When login gets an HTTP {0} response, the page shows a server error, not a password error [B9]")
    @ValueSource(ints = {500, 502})
    void loginWhenServerErrors(int status) {
        TestUser user = registerUser();
        LoginPage login = new LoginPage(page).open();
        onApi("POST", "/auth/login", route -> fulfillError(route, status));

        login.login(user.email(), user.password());

        assertLoginFailedCleanly(login);
    }

    @Test
    @DisplayName("NET-03: When the project list fails to load, the dashboard does not claim there are no projects [B8]")
    void dashboardWhenProjectListFails() {
        TestUser user = registerUser();
        createProject(user);
        openLoggedInAs(user);
        AtomicInteger failures = new AtomicInteger();
        onApi("GET", "/projects", route -> {
            failures.incrementAndGet();
            fulfillError(route, 500);
        });

        DashboardPage dashboard = new DashboardPage(page).open();

        // The app retries a failed query once, so wait for both attempts before judging what the page shows.
        page.waitForCondition(() -> failures.get() >= 2);
        page.waitForTimeout(500);
        assertThat(dashboard.greeting).isVisible();
        assertThat(dashboard.emptyState).isHidden();
    }

    @Test
    @DisplayName("NET-04: When creating a project fails, an error is shown and the form keeps what was typed")
    void createProjectWhenRequestFails() {
        TestUser user = registerUser();
        openLoggedInAs(user);
        DashboardPage dashboard = new DashboardPage(page).open();
        onApi("POST", "/projects", Route::abort);
        String name = TestData.newProjectName();

        dashboard.createProject(name, "Kept description");

        assertThat(toast("Failed to create project")).isVisible();
        assertThat(dashboard.projectModal).isVisible();
        assertThat(dashboard.projectNameInput).hasValue(name);
        assertThat(dashboard.projectDescriptionInput).hasValue("Kept description");
        assertEquals(0, db.count("SELECT COUNT(*) FROM projects WHERE owner_id = ?", user.id()));
    }

    @Test
    @DisplayName("NET-05: Double-clicking Create Project on a slow connection creates the project only once [B18]")
    void createProjectOnSlowConnection() {
        TestUser user = registerUser();
        openLoggedInAs(user);
        DashboardPage dashboard = new DashboardPage(page).open();
        List<Route> held = new CopyOnWriteArrayList<>();
        onApi("POST", "/projects", held::add);
        dashboard.newProjectButton.click();
        dashboard.projectNameInput.fill(TestData.newProjectName());

        dashboard.createProjectButton.dblclick();

        assertThat(dashboard.createProjectButton).isDisabled();
        assertThat(dashboard.createProjectButton).hasText("Creating...");
        page.waitForTimeout(500);
        held.forEach(Route::resume);
        assertThat(dashboard.projectModal).isHidden();
        assertEquals(1, db.count("SELECT COUNT(*) FROM projects WHERE owner_id = ?", user.id()),
                "projects created by one double-click (" + held.size() + " create requests sent)");
    }

    @Test
    @DisplayName("NET-08: When the project lookup returns 404, the project page says the project was not found")
    void projectPageWhenProjectIsMissing() {
        TestUser user = registerUser();
        long projectId = createProject(user);
        openLoggedInAs(user);
        onApi("GET", "/projects/" + projectId, route -> route.fulfill(new Route.FulfillOptions()
                .setStatus(404).setContentType("application/json")
                .setBody("{\"status\":404,\"message\":\"Project not found with id: " + projectId + "\"}")));

        ProjectPage project = new ProjectPage(page).open(projectId);

        assertThat(project.notFound).isVisible();
        assertThat(new Sidebar(page).signOutButton).isVisible();
    }

    private long createProject(TestUser user) {
        return api.as(user).createProject(TestData.newProjectName(), null).get("id").asLong();
    }

    private void assertLoginFailedCleanly(LoginPage login) {
        String shown = firstToastText();
        assertThat(page).hasURL(Pattern.compile("/login$"));
        assertThat(login.signInButton).isEnabled();
        assertNull(savedAuth());
        assertFalse(shown.contains("Invalid"), "the password was right, but the page said: " + shown);
    }

    // Lets every other request through and hands matching ones to the given action.
    private void onApi(String method, String path, Consumer<Route> action) {
        page.route("**/api" + path, route -> {
            if (route.request().method().equals(method)) {
                action.accept(route);
            } else {
                route.resume();
            }
        });
    }

    // A backend 500 comes back as JSON from Spring; a 502 is nginx's own HTML page when the backend is unreachable.
    private static void fulfillError(Route route, int status) {
        if (status == 502) {
            route.fulfill(new Route.FulfillOptions().setStatus(502).setContentType("text/html").setBody(BAD_GATEWAY_PAGE));
        } else {
            route.fulfill(new Route.FulfillOptions().setStatus(status).setContentType("application/json")
                    .setBody("{\"status\":" + status + ",\"message\":\"An unexpected error occurred\"}"));
        }
    }

    // Toasts disappear after a few seconds, so read the text as soon as one appears.
    private String firstToastText() {
        Locator toast = page.getByRole(AriaRole.STATUS).first();
        assertThat(toast).isVisible();
        return toast.textContent();
    }
}
