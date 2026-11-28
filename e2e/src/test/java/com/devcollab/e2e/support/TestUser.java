package com.devcollab.e2e.support;

import com.fasterxml.jackson.databind.JsonNode;

public record TestUser(String name, String email, String password, long id,
                       String accessToken, String refreshToken, JsonNode profile) {

    public static TestUser from(TestData.NewUser user, JsonNode authResponse) {
        return new TestUser(
                user.name(),
                user.email(),
                user.password(),
                authResponse.at("/user/id").asLong(),
                authResponse.get("accessToken").asText(),
                authResponse.get("refreshToken").asText(),
                authResponse.get("user"));
    }
}
