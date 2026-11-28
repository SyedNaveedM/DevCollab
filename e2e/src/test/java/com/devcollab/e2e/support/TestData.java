package com.devcollab.e2e.support;

import java.util.UUID;

public final class TestData {

    public record NewUser(String name, String email, String password) {

        public NewUser withName(String name) {
            return new NewUser(name, email, password);
        }

        public NewUser withEmail(String email) {
            return new NewUser(name, email, password);
        }

        public NewUser withPassword(String password) {
            return new NewUser(name, email, password);
        }
    }

    private TestData() {
    }

    public static String uniqueId() {
        return UUID.randomUUID().toString().substring(0, 8);
    }

    public static NewUser newUser() {
        String id = uniqueId();
        return new NewUser("Test User " + id, "e2e." + id + "@test.io", "Passw0rd!");
    }

    public static String newProjectName() {
        return "Project " + uniqueId();
    }

    public static String newTaskTitle() {
        return "Task " + uniqueId();
    }
}
