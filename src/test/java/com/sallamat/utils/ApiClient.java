package com.sallamat.utils;

import com.fasterxml.jackson.databind.JsonNode;
import com.sallamat.core.Json;
import org.testng.Reporter;

import java.io.IOException;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.stream.Collectors;

/**
 * بديل request (APIRequestContext) بتاع Playwright للـ API tests:
 * HttpClient بكوكيز (كل تيست client جديد = context جديد) + طباعة الـ call (sendAndLog).
 */
public class ApiClient {

    public record Res(int status, String statusText, String text, long timeMs) {
        public JsonNode json() {
            JsonNode n = Json.parse(text);
            if (n == null) throw new IllegalStateException("Response is not JSON: " + text);
            return n;
        }
    }

    private final HttpClient http = HttpClient.newBuilder()
            .cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(30))
            .build();

    public Res get(String url) {
        return send(HttpRequest.newBuilder(URI.create(url)).GET().build());
    }

    /** POST form (application/x-www-form-urlencoded) */
    public Res postForm(String url, Map<String, String> headers, Map<String, String> form) {
        String body = form.entrySet().stream()
                .map(e -> URLEncoder.encode(e.getKey(), StandardCharsets.UTF_8) + "=" + URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8))
                .collect(Collectors.joining("&"));
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(url))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body));
        headers.forEach(b::header);
        return send(b.build());
    }

    private Res send(HttpRequest req) {
        long start = System.currentTimeMillis();
        try {
            HttpResponse<String> r = http.send(req, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            return new Res(r.statusCode(), "", r.body(), System.currentTimeMillis() - start);
        } catch (IOException e) {
            throw new IllegalStateException("Request failed: " + req.uri(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }

    /**
     * بيبعت الـ request ويطبعه في التيرمنال بنفس شكل الـ UI tests (Payload / Response)
     * ويضيفه للريبورت.
     */
    public static Res sendAndLog(String label, String method, String url, Map<String, String> requestBody,
                                 java.util.function.Supplier<Res> send,
                                 BiFunction<Integer, String, AuthResult.Verdict> interpret) {
        Res res = send.get();
        AuthResult.Verdict verdict = interpret == null ? null : interpret.apply(res.status(), res.text());
        // لو الـ server رجّع 200 بس النتيجة فشل (زي next-auth) بنعرض الـ status الحقيقي
        int effective = verdict != null && !verdict.ok() ? verdict.status() : res.status();

        ApiLogFormat.ApiCall call = new ApiLogFormat.ApiCall();
        call.label = label;
        call.method = method;
        call.url = url;
        call.status = effective;
        call.statusText = effective != res.status() ? "(server sent " + res.status() + ")" : "";
        call.timeMs = res.timeMs();
        call.requestBody = requestBody == null ? null : Json.compact(new LinkedHashMap<>(requestBody));
        call.requestContentType = "application/json";
        call.responseText = res.text();
        if (verdict != null) {
            call.resultLine = "Result: " + (verdict.ok() ? "✅ SUCCESS" : "❌ FAILED") + " – " + verdict.reason();
            call.resultOk = verdict.ok();
        }
        String[] out = ApiLogFormat.format(call, false);
        if (out != null) {
            System.out.println("\n" + out[1] + "\n");
            Reporter.log("<pre>" + out[0].replace("<", "&lt;") + "</pre>");
        }
        return res;
    }
}
