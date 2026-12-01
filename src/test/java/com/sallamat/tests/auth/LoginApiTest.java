package com.sallamat.tests.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.sallamat.base.ReportListener;
import com.sallamat.core.TestData;
import com.sallamat.utils.ApiClient;
import com.sallamat.utils.AuthResult;
import com.sallamat.utils.AuthResult.Verdict;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Listeners;
import org.testng.annotations.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;

/**
 * login.api.spec.ts – API tests (من غير براوزر).
 * كل تيست بـ client جديد (كوكيز جديدة) زي request fixture في Playwright.
 */
@Listeners(ReportListener.class)
public class LoginApiTest {

    private static final String BASE_URL = "https://demo.sallamaat.com";

    private ApiClient request;

    @BeforeMethod
    public void newClient() {
        request = new ApiClient();
    }

    private String getCsrfToken() {
        String url = BASE_URL + "/api/auth/csrf";
        ApiClient.Res res = ApiClient.sendAndLog("GET csrf", "GET", url, null, () -> request.get(url), null);
        assertEquals(res.status(), 200);
        String token = res.json().path("csrfToken").asText("");
        assertFalse(token.isEmpty(), "csrfToken is empty");
        return token;
    }

    private Verdict postLogin(String label, Map<String, String> form) {
        String url = BASE_URL + "/api/auth/callback/credentials";
        ApiClient.Res res = ApiClient.sendAndLog(label, "POST", url, form,
                () -> request.postForm(url, Map.of("X-Auth-Return-Redirect", "1", "Origin", BASE_URL), form),
                AuthResult::interpretAuth);
        return AuthResult.interpretAuth(res.status(), res.text());
    }

    private Verdict login(String email, String password) {
        String csrfToken = getCsrfToken();
        Map<String, String> form = new LinkedHashMap<>();
        form.put("email", email);
        form.put("password", password);
        form.put("csrfToken", csrfToken);
        form.put("callbackUrl", "/home");
        return postLogin("POST login", form);
    }

    private JsonNode getSession() {
        String url = BASE_URL + "/api/auth/session";
        ApiClient.Res res = ApiClient.sendAndLog("GET session", "GET", url, null, () -> request.get(url), null);
        assertEquals(res.status(), 200);
        return res.json();
    }

    @Test(description = "GET csrf returns a token")
    public void csrfReturnsToken() {
        assertTrue(getCsrfToken().length() > 10);
    }

    @Test(description = "login with valid credentials succeeds")
    public void validLoginSucceeds() {
        Verdict v = login(TestData.validUser().email(), TestData.validUser().password());
        assertTrue(v.ok(), "Login failed [" + v.status() + "]: " + v.reason());
    }

    @Test(description = "login with valid credentials creates an authenticated session")
    public void validLoginCreatesSession() {
        Verdict v = login(TestData.validUser().email(), TestData.validUser().password());
        assertTrue(v.ok(), "Login failed [" + v.status() + "]: " + v.reason());
        JsonNode session = getSession();
        assertTrue(session != null && session.has("user"), "No user in session after login");
    }

    @Test(description = "login with wrong password fails with 401")
    public void wrongPasswordFails() {
        Verdict v = login(TestData.invalidUser().email(), TestData.invalidUser().password());
        assertFalse(v.ok(), "Login should have failed but succeeded");
        assertEquals(v.status(), 401, v.reason());
        JsonNode session = getSession();
        assertTrue(session == null || !session.has("user"), "Session was created despite wrong password");
    }

    @Test(description = "login without csrf token is rejected")
    public void loginWithoutCsrfRejected() {
        Map<String, String> form = new LinkedHashMap<>();
        form.put("email", TestData.validUser().email());
        form.put("password", TestData.validUser().password());
        form.put("callbackUrl", "/home");
        Verdict v = postLogin("POST login (no csrf)", form);
        assertFalse(v.ok(), "Login should have been rejected");
        assertTrue(v.status() >= 400, v.reason());
    }

    @Test(description = "login with empty fields fails")
    public void emptyFieldsFail() {
        Verdict v = login("", "");
        assertFalse(v.ok(), "Login should have failed with empty fields");
        assertTrue(v.status() >= 400, v.reason());
    }
}
