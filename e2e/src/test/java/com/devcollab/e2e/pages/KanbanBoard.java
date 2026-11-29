package com.devcollab.e2e.pages;

import com.microsoft.playwright.Locator;
import com.microsoft.playwright.Mouse;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.BoundingBox;

public class KanbanBoard {

    private final Page page;

    public final Locator newTaskInput;

    public KanbanBoard(Page page) {
        this.page = page;
        this.newTaskInput = page.getByPlaceholder("Task name... (Enter to create)");
    }

    public Locator column(String status) {
        return page.locator("[id='" + status + "']");
    }

    public Locator card(String taskTitle) {
        return page.locator(".task-card").filter(new Locator.FilterOptions().setHasText(taskTitle));
    }

    public Locator cardIn(String status, String taskTitle) {
        return column(status).locator(".task-card").filter(new Locator.FilterOptions().setHasText(taskTitle));
    }

    public Locator columnCount(String status) {
        return column(status).locator("h3 + span");
    }

    public void startAdding(String status) {
        column(status).locator("button").first().click();
    }

    public void addTask(String status, String title) {
        startAdding(status);
        newTaskInput.fill(title);
        newTaskInput.press("Enter");
    }

    public void addTaskWithButton(String status, String title) {
        startAdding(status);
        newTaskInput.fill(title);
        column(status).getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Add").setExact(true)).click();
    }

    public void dragCard(String taskTitle, Locator target) {
        drag(card(taskTitle), target);
    }

    // dnd-kit only starts a drag after the pointer moves 8px, so the mouse is moved in small steps.
    private void drag(Locator source, Locator target) {
        BoundingBox from = source.boundingBox();
        BoundingBox to = target.boundingBox();
        // The Done column runs past the right edge of a 1280px window. Aim at the part of the target that is on
        // screen, as a user would; Firefox ignores mouse events outside the window, unlike Chromium.
        double right = Math.min(to.x + to.width, page.viewportSize().width);
        double toX = (to.x + right) / 2;
        page.mouse().move(from.x + from.width / 2, from.y + from.height / 2);
        page.mouse().down();
        page.mouse().move(from.x + from.width / 2 + 10, from.y + from.height / 2 + 10, new Mouse.MoveOptions().setSteps(5));
        page.mouse().move(toX, to.y + to.height / 2, new Mouse.MoveOptions().setSteps(20));
        page.mouse().up();
    }
}
