package com.devcollab.e2e.tests;

import com.devcollab.e2e.pages.LoginPage;
import com.devcollab.e2e.support.BaseTest;
import com.devcollab.e2e.support.TestUser;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Route;
import com.microsoft.playwright.options.AriaRole;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.function.Consumer;
import java.util.regex.Pattern;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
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
