package com.devcollab.e2e.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

public class Sidebar {

    private final Page page;

    public final Locator signOutButton;
    public final Locator projectLinks;

    public Sidebar(Page page) {
        this.page = page;
        this.signOutButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Sign out"));
        this.projectLinks = page.locator("nav a[href^='/projects/']");
    }

    public Locator projectLink(long projectId) {
        return page.locator("nav a[href='/projects/" + projectId + "']");
    }

    public void signOut() {
        signOutButton.click();
    }
}
