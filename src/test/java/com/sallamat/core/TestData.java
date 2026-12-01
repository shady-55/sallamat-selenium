package com.sallamat.core;

import com.fasterxml.jackson.databind.JsonNode;

/** بيقرا src/test/resources/testdata/testdata.json (نفس الملف بتاع مشروع Playwright) */
public final class TestData {

    private TestData() {}

    public record User(String email, String password) {}

    private static final JsonNode ROOT = Json.parse(Config.resource("testdata/testdata.json"));

    public static User validUser() {
        return user("validUser");
    }

    public static User invalidUser() {
        return user("invalidUser");
    }

    private static User user(String key) {
        JsonNode u = ROOT.path(key);
        return new User(u.path("email").asText(""), u.path("password").asText(""));
    }
}
