package com.devcollab.e2e.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

public class Sidebar {

    public final Locator signOutButton;

    public Sidebar(Page page) {
        this.signOutButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Sign out"));
    }

    public void signOut() {
        signOutButton.click();
    }
}
