package com.devcollab.e2e.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

public class ProjectPage {

    private final Page page;

    public final Locator title;
    public final Locator statusBadge;
    public final Locator completion;
    public final Locator notFound;
    public final Locator listRows;
    public final Locator activityEntries;

    public ProjectPage(Page page) {
        this.page = page;
        this.title = page.locator("main h1");
        this.statusBadge = title.locator("xpath=following-sibling::span");
        this.completion = page.getByText("% complete");
        this.notFound = page.getByText("Project not found");
        this.listRows = page.locator("main tbody tr");
        this.activityEntries = page.locator("main div.card")
                .filter(new Locator.FilterOptions().setHasText("Recent Activity"))
                .locator("div.space-y-3 > div");
    }

    public ProjectPage open(long projectId) {
        page.navigate("/projects/" + projectId);
        return this;
    }

    public void openTab(String name) {
        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName(name).setExact(true)).click();
    }

    public Locator listRow(String taskTitle) {
        return listRows.filter(new Locator.FilterOptions().setHasText(taskTitle));
    }
}
