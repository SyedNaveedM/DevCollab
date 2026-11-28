package com.devcollab.e2e.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

public class MembersPanel {

    private final Page page;

    public final Locator inviteMemberButton;
    public final Locator emailInput;
    public final Locator inviteButton;
    public final Locator peopleCount;
    public final Locator rows;

    public MembersPanel(Page page) {
        this.page = page;
        this.inviteMemberButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Invite Member"));
        this.emailInput = page.locator("#invite-email-input");
        this.inviteButton = page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Invite").setExact(true));
        this.peopleCount = page.getByText("in this project");
        this.rows = page.locator("main div.divide-y > div");
    }

    public void invite(String email) {
        inviteMemberButton.click();
        emailInput.fill(email);
        inviteButton.click();
    }

    public Locator row(String email) {
        return rows.filter(new Locator.FilterOptions().setHasText(email));
    }

    public Locator removeButton(String email) {
        return row(email).getByTitle("Remove member");
    }

    public void removeAndConfirm(String email) {
        page.onceDialog(dialog -> dialog.accept());
        removeButton(email).click();
    }
}
