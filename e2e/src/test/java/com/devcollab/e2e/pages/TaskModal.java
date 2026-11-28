package com.devcollab.e2e.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;

public class TaskModal {

    private final Page page;

    public final Locator root;
    public final Locator title;
    public final Locator badges;
    public final Locator editButton;
    public final Locator saveButton;
    public final Locator cancelButton;
    public final Locator deleteButton;
    public final Locator closeButton;
    public final Locator titleInput;
    public final Locator descriptionInput;
    public final Locator description;
    public final Locator commentInput;
    public final Locator postButton;
    public final Locator commentsHeading;
    public final Locator comments;

    public TaskModal(Page page) {
        this.page = page;
        this.root = page.locator("div.fixed.inset-0").filter(new Locator.FilterOptions()
                .setHas(page.getByPlaceholder("Write a comment...")));
        this.title = root.locator("h2");
        this.badges = title.locator("xpath=following-sibling::div[1]");
        this.editButton = button("Edit");
        this.saveButton = button("Save");
        this.cancelButton = button("Cancel");
        this.deleteButton = root.locator("button.btn-danger");
        this.closeButton = root.locator("button.btn-ghost.p-2");
        this.titleInput = root.locator("input").first();
        this.descriptionInput = root.getByPlaceholder("Add a description...");
        this.description = root.locator("h4:text-is('Description') + p");
        this.commentInput = root.getByPlaceholder("Write a comment...");
        this.postButton = button("Post");
        this.commentsHeading = root.locator("h4").filter(new Locator.FilterOptions().setHasText("Comments ("));
        this.comments = root.locator("div.flex-1.bg-surface-800");
    }

    public Locator field(String label) {
        return root.getByText(label + ":").locator("xpath=..");
    }

    public void chooseOption(String label) {
        button(label).click();
    }

    public void save() {
        saveButton.click();
    }

    public void deleteAndConfirm() {
        page.onceDialog(dialog -> dialog.accept());
        deleteButton.click();
    }

    public void deleteAndDismiss() {
        page.onceDialog(dialog -> dialog.dismiss());
        deleteButton.click();
    }

    public void postComment(String text) {
        commentInput.fill(text);
        postButton.click();
    }

    public void clickBackdrop() {
        root.click(new Locator.ClickOptions().setPosition(5, 5));
    }

    private Locator button(String name) {
        return root.getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName(name).setExact(true));
    }
}
