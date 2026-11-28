package com.devcollab.e2e.tests;

import com.devcollab.e2e.pages.DashboardPage;
import com.devcollab.e2e.support.BaseTest;
import com.devcollab.e2e.support.Config;
import com.microsoft.playwright.options.BoundingBox;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

// Only meaningful on a phone, so it runs when E2E_DEVICE is set and is skipped on desktop runs.
@Tag("cross-browser")
class MobileLayoutTest extends BaseTest {

    @Test
    @DisplayName("XB-01: On a phone, the page content gets most of the screen instead of being squeezed beside the sidebar [B19]")
    void contentUsesTheScreenOnPhones() {
        assumeTrue(Config.DEVICE != null, "runs only with E2E_DEVICE set");
        openLoggedInAs(registerUser());
        DashboardPage dashboard = new DashboardPage(page).open();
        assertThat(dashboard.greeting).isAttached();

        int screenWidth = page.viewportSize().width;
        BoundingBox content = page.locator("main").boundingBox();

        assertTrue(content.width >= screenWidth * 0.8, String.format(
                "page content is %.0fpx wide on a %dpx screen; the sidebar takes the rest", content.width, screenWidth));
    }
}
