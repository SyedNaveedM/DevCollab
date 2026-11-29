package com.devcollab.e2e.support;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.microsoft.playwright.APIRequest;
import com.microsoft.playwright.APIRequestContext;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.Response;
import com.microsoft.playwright.options.AriaRole;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@ExtendWith(ScreenshotOnFailure.class)
public abstract class BaseTest {

    private static final ObjectMapper JSON = new ObjectMapper();

    protected static Playwright playwright;
    protected static Browser browser;
    protected static Api api;
    protected static Db db;
    private static APIRequestContext requestContext;

    protected BrowserContext context;
    protected Page page;

    @BeforeAll
    static void startPlaywright() {
        playwright = Playwright.create();
        browser = browserType().launch(new BrowserType.LaunchOptions().setHeadless(Config.HEADLESS));
        requestContext = playwright.request().newContext(
                new APIRequest.NewContextOptions().setBaseURL(Config.BASE_URL));
        api = new Api(requestContext);
        db = new Db();
    }

    @AfterAll
    static void stopPlaywright() {
        db.close();
        requestContext.dispose();
        playwright.close();
    }

    @BeforeEach
    void openPage() {
        context = browser.newContext(contextOptions());
        page = context.newPage();
    }

    @AfterEach
    void closePage() {
        context.close();
    }

    protected TestUser registerUser() {
        TestData.NewUser user = TestData.newUser();
        return TestUser.from(user, api.register(user));
    }

    // Starts a fresh browser context that is already signed in as the user, the same way the app stores a login.
    protected void openLoggedInAs(TestUser user) {
        openLoggedInAs(user, contextOptions());
    }

    protected void openLoggedInAs(TestUser user, String timezoneId) {
        openLoggedInAs(user, contextOptions().setTimezoneId(timezoneId).setLocale("en-US"));
    }

    private void openLoggedInAs(TestUser user, Browser.NewContextOptions options) {
        context.close();
        context = browser.newContext(options.setStorageState(storageStateFor(user)));
        page = context.newPage();
    }

    protected Locator toast(String text) {
        return page.getByRole(AriaRole.STATUS).filter(new Locator.FilterOptions().setHasText(text));
    }

    protected String savedAuth() {
        return (String) page.evaluate("() => localStorage.getItem('devcollab_auth')");
    }

    // Records every API request the current page sends with this method to a URL containing "/api" + path.
    protected List<String> watchApi(String method, String path) {
        List<String> seen = new CopyOnWriteArrayList<>();
        page.onRequest(request -> {
            if (request.method().equals(method) && request.url().contains("/api" + path)) {
                seen.add(request.url());
            }
        });
        return seen;
    }

    protected Response waitForApi(String method, String path, Runnable action) {
        return page.waitForResponse(
                response -> response.request().method().equals(method) && response.url().contains("/api" + path),
                action);
    }

    private static Browser.NewContextOptions contextOptions() {
        // Full HD, so the whole Kanban board fits on screen and drags never happen at a scrolling edge.
        return new Browser.NewContextOptions().setBaseURL(Config.BASE_URL).setViewportSize(1920, 1080);
    }

    private static BrowserType browserType() {
        return switch (Config.BROWSER) {
            case "firefox" -> playwright.firefox();
            case "webkit" -> playwright.webkit();
            default -> playwright.chromium();
        };
    }

    private static String storageStateFor(TestUser user) {
        ObjectNode auth = JSON.createObjectNode()
                .put("accessToken", user.accessToken())
                .put("refreshToken", user.refreshToken())
                .set("user", user.profile());

        ObjectNode state = JSON.createObjectNode();
        state.putArray("cookies");
        state.putArray("origins").addObject()
                .put("origin", Config.BASE_URL)
                .putArray("localStorage").addObject()
                .put("name", "devcollab_auth")
                .put("value", auth.toString());
        return state.toString();
    }
}
