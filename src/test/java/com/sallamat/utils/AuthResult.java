package com.sallamat.utils;

import com.fasterxml.jackson.databind.JsonNode;
import com.sallamat.core.Json;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;

/** بيترجم رد NextAuth (بيرجّع 200 حتى لو اللوجين فشل) لنتيجة حقيقية */
public final class AuthResult {

    private AuthResult() {}

    public record Verdict(boolean ok, int status, String reason) {}

    private record Known(int status, String reason) {}

    private static final Map<String, Known> KNOWN_ERRORS = Map.of(
            "CredentialsSignin", new Known(401, "Invalid email or password"),
            "MissingCSRF", new Known(403, "Missing or invalid CSRF token"),
            "AccessDenied", new Known(403, "Access denied"),
            "Configuration", new Known(500, "Server auth configuration error"),
            "Verification", new Known(400, "Verification failed or token expired"));

    public static Verdict interpretAuth(int httpStatus, String text) {
        if (httpStatus >= 400) return new Verdict(false, httpStatus, "Server returned HTTP " + httpStatus);

        JsonNode body = Json.parse(text);
        if (body == null) return new Verdict(false, 500, "Response is not valid JSON");
        String url = body.path("url").asText("");
        if (url.isEmpty()) return new Verdict(false, 500, "Response has no \"url\" field");

        String error = null;
        String query = URI.create("https://demo.sallamaat.com").resolve(url).getRawQuery();
        if (query != null) {
            for (String pair : query.split("&")) {
                if (pair.startsWith("error=")) error = URLDecoder.decode(pair.substring(6), StandardCharsets.UTF_8);
            }
        }
        if (error != null && !error.isEmpty()) {
            Known known = KNOWN_ERRORS.get(error);
            return known != null
                    ? new Verdict(false, known.status(), known.reason() + " (error=" + error + ")")
                    : new Verdict(false, 400, "Login failed (error=" + error + ")");
        }
        return new Verdict(true, 200, "Login successful");
    }
}
