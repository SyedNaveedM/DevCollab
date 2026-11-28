package com.devcollab.e2e.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

public class DashboardPage {

    private final Page page;

    public final Locator greeting;
    public final Locator emptyState;

    public DashboardPage(Page page) {
        this.page = page;
        this.greeting = page.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setLevel(1))
                .filter(new Locator.FilterOptions().setHasText("Good morning"));
        this.emptyState = page.getByText("No projects yet");
    }

    public DashboardPage open() {
        page.navigate("/dashboard");
        return this;
    }
}
