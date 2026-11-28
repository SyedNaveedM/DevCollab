package com.devcollab.e2e.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

public class DashboardPage {

    private final Page page;

    public final Locator greeting;
    public final Locator emptyState;
    public final Locator newProjectButton;
    public final Locator projectCards;

    public final Locator projectModal;
    public final Locator projectNameInput;
    public final Locator projectDescriptionInput;
    public final Locator createProjectButton;
    public final Locator cancelButton;

    public DashboardPage(Page page) {
        this.page = page;
        this.greeting = page.getByRole(AriaRole.HEADING, new Page.GetByRoleOptions().setLevel(1))
                .filter(new Locator.FilterOptions().setHasText("Good morning"));
        this.emptyState = page.getByText("No projects yet");
        this.newProjectButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("New Project"));
        this.projectCards = page.locator("main a[href^='/projects/']");

        this.projectModal = page.locator("form").filter(new Locator.FilterOptions()
                .setHas(page.getByPlaceholder("My awesome project")));
        this.projectNameInput = page.getByPlaceholder("My awesome project");
        this.projectDescriptionInput = page.getByPlaceholder("What are you building?");
        this.createProjectButton = projectModal.locator("button[type=submit]");
        this.cancelButton = projectModal.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Cancel"));
    }

    public DashboardPage open() {
        page.navigate("/dashboard");
        return this;
    }

    public void createProject(String name, String description) {
        newProjectButton.click();
        projectNameInput.fill(name);
        projectDescriptionInput.fill(description);
        createProjectButton.click();
    }

    public Locator projectCard(long projectId) {
        return page.locator("main a[href='/projects/" + projectId + "']");
    }

    public Locator stat(String label) {
        return page.locator("div.card")
                .filter(new Locator.FilterOptions().setHas(page.getByText(label, new Page.GetByTextOptions().setExact(true))))
                .locator("p.text-3xl");
    }
}
