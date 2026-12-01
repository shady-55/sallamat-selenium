package com.sallamat.utils;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.node.TextNode;
import com.sallamat.core.ApiResponse;
import com.sallamat.core.Config;
import com.sallamat.core.Json;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * طباعة الـ API calls في التيرمنال بشكل مختصر زي تابات الـ DevTools (نفس مشروع Playwright):
 *
 *   ━━━ ✅ GET 200 OK · 312 ms ━━━
 *   https://api.demo.sallamaat.com/api/campaign?...
 *   ▸ Payload   ➜ الـ query params أو الـ request body
 *   ▸ Response  ➜ الـ JSON نفسه (بيتقص لو طويل)
 *
 * - نفس الـ call لو اتكرر ورا بعض (خلال 5 ثواني) بيتطبع مرة واحدة بس
 * - الباسوورد والتوكن بيتخفوا (SHOW_SECRETS=1 لعرضهم)
 * - طول الـ Response: API_LOG_BODY=3000 (الافتراضي 1200)
 */
public final class ApiLogFormat {

    private ApiLogFormat() {}

    private static final String RESET = "\u001B[0m", BOLD = "\u001B[1m", DIM = "\u001B[2m",
            RED = "\u001B[31m", GREEN = "\u001B[32m", YELLOW = "\u001B[33m", CYAN = "\u001B[36m";

    private static final Set<String> SENSITIVE_KEYS = Set.of("password", "csrftoken", "token", "access_token", "refresh_token", "authorization");
    private static final boolean SHOW_SECRETS = Config.flag("SHOW_SECRETS");
    private static final int MAX_RESPONSE = Config.number("API_LOG_BODY", 1200);
    private static final long DEDUPE_WINDOW_MS = 5000;

    static boolean isSensitive(String key) {
        return SENSITIVE_KEYS.contains(key.toLowerCase()) || key.toLowerCase().contains("password");
    }

    public static JsonNode maskSecrets(JsonNode value) {
        if (SHOW_SECRETS || value == null) return value;
        if (value.isArray()) {
            ArrayNode out = Json.MAPPER.createArrayNode();
            value.forEach(v -> out.add(maskSecrets(v)));
            return out;
        }
        if (value.isObject()) {
            ObjectNode out = Json.MAPPER.createObjectNode();
            Iterator<Map.Entry<String, JsonNode>> it = value.fields();
            while (it.hasNext()) {
                Map.Entry<String, JsonNode> e = it.next();
                out.set(e.getKey(), isSensitive(e.getKey()) ? TextNode.valueOf("********") : maskSecrets(e.getValue()));
            }
            return out;
        }
        return value;
    }

    private static String color(int status) {
        if (status >= 500) return RED;
        if (status >= 400) return YELLOW;
        if (status >= 300) return CYAN;
        return GREEN;
    }

    private static String indent(String text) {
        return "  " + text.replace("\n", "\n  ");
    }

    private static String decode(String s) {
        try {
            return URLDecoder.decode(s, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return s;
        }
    }

    // ============= Payload =============

    public static String buildPayload(String url, String body, String contentType, String note) {
        List<String> lines = new ArrayList<>();
        if (note != null && !note.isBlank()) lines.add(note);

        String query = null;
        try {
            query = URI.create(url.replace(" ", "%20")).getRawQuery();
        } catch (IllegalArgumentException ignored) {
            // URL غريب
        }
        if (query != null) {
            Map<String, List<String>> params = new LinkedHashMap<>();
            for (String pair : query.split("&")) {
                int i = pair.indexOf('=');
                String k = decode(i < 0 ? pair : pair.substring(0, i));
                String v = i < 0 ? "" : decode(pair.substring(i + 1));
                params.computeIfAbsent(k, x -> new ArrayList<>()).add(v);
            }
            params.forEach((k, v) -> lines.add(k + ": " + String.join(", ", v)));
        }

        if (body != null && !body.isEmpty()) {
            String ct = contentType == null ? "" : contentType;
            if (ct.contains("application/x-www-form-urlencoded")) {
                for (String pair : body.split("&")) {
                    int i = pair.indexOf('=');
                    String k = decode(i < 0 ? pair : pair.substring(0, i));
                    String v = i < 0 ? "" : decode(pair.substring(i + 1));
                    lines.add(k + ": " + (!SHOW_SECRETS && isSensitive(k) ? "********" : v));
                }
            } else {
                JsonNode json = Json.parse(body);
                lines.add(json != null ? Json.pretty(maskSecrets(json)) : body.substring(0, Math.min(500, body.length())));
            }
        }
        return lines.isEmpty() ? "(none)" : String.join("\n", lines);
    }

    // ============= Response =============

    public static String buildResponse(String text, int max) {
        if (text == null || text.isEmpty()) return "(empty)";
        JsonNode json = Json.parse(text);
        String pretty = json != null ? Json.pretty(maskSecrets(json)) : text;
        return pretty.length() > max
                ? pretty.substring(0, max) + "\n… (truncated – " + pretty.length() + " chars, set API_LOG_BODY to see more)"
                : pretty;
    }

    // ============= Print once =============

    private static final Map<String, Long> RECENTLY_PRINTED = new HashMap<>();

    private static synchronized boolean isDuplicate(String key) {
        long now = System.currentTimeMillis();
        RECENTLY_PRINTED.entrySet().removeIf(e -> now - e.getValue() > DEDUPE_WINDOW_MS);
        if (RECENTLY_PRINTED.containsKey(key)) return true;
        RECENTLY_PRINTED.put(key, now);
        return false;
    }

    /** call واحد عشان يتطبع */
    public static final class ApiCall {
        public String label;
        public String method;
        public String url;
        public int status;
        public String statusText;
        public Long timeMs;
        public String requestBody;
        public String requestContentType;
        public String requestNote;
        public String responseText = "";
        public String resultLine;
        public Boolean resultOk;
        public boolean fullResponse;

        public static ApiCall from(ApiResponse r) {
            ApiCall c = new ApiCall();
            c.method = r.method;
            c.url = r.url;
            c.status = r.status;
            c.statusText = r.statusText;
            c.timeMs = r.timeMs();
            c.requestBody = r.requestBody;
            c.requestContentType = r.requestContentType;
            c.requestNote = r.requestNote;
            c.responseText = r.isFile ? "<file download – " + r.contentType + ">" : r.text;
            return c;
        }
    }

    /** { plain, colored } – أو null لو الـ call مكرر */
    public static String[] format(ApiCall call, boolean dedupe) {
        String text = call.responseText == null ? "" : call.responseText;
        String key = call.method + " " + call.url + " " + call.status + " " + text.length() + ":" + text.substring(0, Math.min(200, text.length()));
        if (dedupe && isDuplicate(key)) return null;

        String icon = call.status >= 400 ? "❌" : "✅";
        String time = call.timeMs != null ? " · " + call.timeMs + " ms" : "";
        String head = (icon + " " + call.method + " " + call.status + " " + (call.statusText == null ? "" : call.statusText)).stripTrailing() + time;
        String label = call.label != null ? call.label + " · " : "";
        String payload = indent(buildPayload(call.url, call.requestBody, call.requestContentType, call.requestNote));
        String response = indent(buildResponse(text, call.fullResponse ? Integer.MAX_VALUE : MAX_RESPONSE));
        String url = decode(call.url);

        StringBuilder plain = new StringBuilder("━━━ ").append(label).append(head).append(" ━━━\n").append(url).append('\n');
        if (call.resultLine != null) plain.append(call.resultLine).append('\n');
        plain.append("▸ Payload\n").append(payload).append("\n▸ Response\n").append(response);

        StringBuilder colored = new StringBuilder(BOLD).append(color(call.status)).append("━━━ ").append(label).append(head)
                .append(" ━━━").append(RESET).append('\n').append(DIM).append(url).append(RESET).append('\n');
        if (call.resultLine != null) {
            colored.append(BOLD).append(Boolean.TRUE.equals(call.resultOk) ? GREEN : RED).append(call.resultLine).append(RESET).append('\n');
        }
        colored.append(CYAN).append("▸ Payload").append(RESET).append('\n').append(payload).append('\n')
                .append(CYAN).append("▸ Response").append(RESET).append('\n').append(response);

        return new String[]{plain.toString(), colored.toString()};
    }

    /** بيطبع الـ call في التيرمنال مرة واحدة بس – بيرجّع النص (plain) */
    public static String print(ApiCall call) {
        String[] out = format(call, true);
        if (out != null) System.out.println("\n" + out[1] + "\n");
        return out == null ? null : out[0];
    }

    // ============= New items only =============

    /**
     * وضع "الأكشن بس": بيعرض الداتا اللي اتعملت في التيست، مش كل داتا الصفحة.
     * - قبل أول أكشن (POST / PUT / PATCH / DELETE): الـ lists بتتسجل بس (baseline) ومش بتتطبع
     * - بعد الأكشن: الـ list بتعرض العناصر الجديدة بس (id جديد + created_at بعد وقت الأكشن)
     */
    public static final class NewItemsTracker {
        private static final long CLOCK_SKEW_MS = 2 * 60 * 1000;
        private final Map<String, Set<String>> seenByEndpoint = new HashMap<>();
        private Long firstActionAt;

        public void markAction(long at) {
            if (firstActionAt == null) firstActionAt = at;
        }

        /** null ➜ مش list | "" ➜ list مفيهاش جديد (متطبعهاش) | غير كده ➜ JSON بالعناصر الجديدة بس */
        public String[] filter(String url, String responseText) {
            JsonNode json = Json.parse(responseText);
            List<String> path = new ArrayList<>();
            ArrayNode list = findList(json, path);
            if (list == null) return null;

            String endpoint;
            try {
                endpoint = URI.create(url.replace(" ", "%20")).getPath();
            } catch (IllegalArgumentException e) {
                endpoint = url;
            }
            boolean hadBaseline = seenByEndpoint.containsKey(endpoint);
            Set<String> seen = seenByEndpoint.computeIfAbsent(endpoint, k -> new HashSet<>());

            ArrayNode fresh = Json.MAPPER.createArrayNode();
            if (firstActionAt != null) {
                for (JsonNode item : list) {
                    if (seen.contains(item.path("id").asText())) continue;
                    Long t = itemTime(item);
                    if (t == null ? hadBaseline : t >= firstActionAt - CLOCK_SKEW_MS) fresh.add(item);
                }
            }
            list.forEach(i -> seen.add(i.path("id").asText()));
            if (fresh.isEmpty()) return new String[]{""};

            String text;
            if (path.isEmpty()) {
                text = Json.compact(fresh);
            } else {
                JsonNode node = json;
                for (String k : path.subList(0, path.size() - 1)) node = node.get(k);
                ((ObjectNode) node).set(path.get(path.size() - 1), fresh);
                text = Json.compact(json);
            }
            return new String[]{text, "🆕 " + fresh.size() + " new item(s) – showing only what this test created"};
        }

        private static ArrayNode findList(JsonNode json, List<String> path) {
            if (json == null) return null;
            if (json.isArray()) {
                if (json.isEmpty()) return null;
                for (JsonNode i : json) if (!i.isObject() || !i.has("id")) return null;
                return (ArrayNode) json;
            }
            if (json.isObject()) {
                Iterator<Map.Entry<String, JsonNode>> it = json.fields();
                while (it.hasNext()) {
                    Map.Entry<String, JsonNode> e = it.next();
                    path.add(e.getKey());
                    ArrayNode found = findList(e.getValue(), path);
                    if (found != null) return found;
                    path.remove(path.size() - 1);
                }
            }
            return null;
        }

        private static Long itemTime(JsonNode item) {
            for (String key : List.of("created_at", "updated_at", "createdAt", "updatedAt")) {
                String v = item.path(key).asText("");
                if (v.isEmpty()) continue;
                try {
                    return OffsetDateTime.parse(v).toInstant().toEpochMilli();
                } catch (DateTimeParseException e) {
                    try {
                        return java.time.LocalDateTime.parse(v.replace(' ', 'T')).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli();
                    } catch (DateTimeParseException ignored) {
                        // شكل تاريخ مش معروف
                    }
                }
            }
            return null;
        }
    }
}
