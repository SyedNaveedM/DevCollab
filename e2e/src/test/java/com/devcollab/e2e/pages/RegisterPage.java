package com.devcollab.e2e.pages;

import com.devcollab.e2e.support.TestData.NewUser;
import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

public class RegisterPage {

    private final Page page;

    public final Locator name;
    public final Locator email;
    public final Locator password;
    public final Locator createAccountButton;
    public final Locator signInLink;

    public RegisterPage(Page page) {
        this.page = page;
        this.name = page.getByPlaceholder("John Doe");
        this.email = page.getByPlaceholder("you@example.com");
        this.password = page.getByPlaceholder("At least 6 characters");
        this.createAccountButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Create Account"));
        this.signInLink = page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Sign in"));
    }

    public RegisterPage open() {
        page.navigate("/register");
        return this;
    }

    public void register(NewUser user) {
        name.fill(user.name());
        email.fill(user.email());
        password.fill(user.password());
        createAccountButton.click();
    }
}
