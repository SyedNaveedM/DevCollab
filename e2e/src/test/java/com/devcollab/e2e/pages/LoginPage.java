package com.devcollab.e2e.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

public class LoginPage {

    private final Page page;

    public final Locator email;
    public final Locator password;
    public final Locator signInButton;
    public final Locator registerLink;

    public LoginPage(Page page) {
        this.page = page;
        this.email = page.getByPlaceholder("you@example.com");
        this.password = page.getByPlaceholder("••••••••");
        this.signInButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Sign in"));
        this.registerLink = page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Create one free"));
    }

    public LoginPage open() {
        page.navigate("/login");
        return this;
    }

    public void login(String email, String password) {
        this.email.fill(email);
        this.password.fill(password);
        signInButton.click();
    }
}
