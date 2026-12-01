package com.sallamat.core;

import com.fasterxml.jackson.databind.JsonNode;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * API call واحد (request + response) زي ما السكريبت المحقون في الصفحة سجّله
 * (src/test/resources/js/injected.js) – بنفس أسامي Response بتاع Playwright.
 */
public class ApiResponse {

    public final String kind;           // request | response | failed
    public final long seq;
    public final long start;            // وقت بداية الـ request (ms)
    public final Long end;
    public final String method;
    public final String url;
    public final int status;
    public final String statusText;
    public final String requestBody;
    public final String requestNote;    // FormData (رفع ملف): اسم الملف ونوعه وحجمه
    public final String requestContentType;
    public final String contentType;
    public final boolean isFile;
    public final String text;

    ApiResponse(Map<String, Object> e) {
        this.kind = str(e.get("kind"));
        this.seq = num(e.get("seq"));
        this.start = num(e.get("start"));
        this.end = e.get("end") == null ? null : num(e.get("end"));
        this.method = str(e.get("method"));
        this.url = str(e.get("url"));
        this.status = (int) num(e.get("status"));
        this.statusText = str(e.get("statusText"));
        this.requestBody = e.get("reqBody") == null ? null : str(e.get("reqBody"));
        this.requestNote = e.get("reqNote") == null ? null : str(e.get("reqNote"));
        this.requestContentType = str(e.get("reqContentType"));
        this.contentType = str(e.get("contentType"));
        this.isFile = Boolean.TRUE.equals(e.get("isFile"));
        this.text = str(e.get("text"));
    }

    private static String str(Object o) {
        return o == null ? "" : String.valueOf(o);
    }

    private static long num(Object o) {
        return o instanceof Number n ? n.longValue() : 0L;
    }

    public String url() { return url; }
    public String method() { return method; }
    public int status() { return status; }
    public String statusText() { return statusText; }
    public boolean ok() { return status >= 200 && status < 300; }
    public String text() { return text; }

    public JsonNode json() {
        JsonNode node = Json.parse(text);
        if (node == null) throw new IllegalStateException("Response is not JSON: " + url);
        return node;
    }

    public Long timeMs() {
        return end == null ? null : end - start;
    }

    /** الـ URL بعد فك الـ encoding (+ = مسافة) – زي decodeURIComponent */
    public String decodedUrl() {
        return decode(url);
    }

    public static String decode(String url) {
        try {
            return URLDecoder.decode(url, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return url;
        }
    }

    /** قيمة query param (زي new URL(url).searchParams.get) */
    public String queryParam(String name) {
        List<String> all = queryParams(name);
        return all.isEmpty() ? null : all.get(0);
    }

    /** كل القيم لنفس الـ param (زي searchParams.getAll) */
    public List<String> queryParams(String name) {
        List<String> out = new ArrayList<>();
        String q = URI.create(url.replace(" ", "%20")).getRawQuery();
        if (q == null) return out;
        for (String pair : q.split("&")) {
            int i = pair.indexOf('=');
            String k = URLDecoder.decode(i < 0 ? pair : pair.substring(0, i), StandardCharsets.UTF_8);
            String v = i < 0 ? "" : URLDecoder.decode(pair.substring(i + 1), StandardCharsets.UTF_8);
            if (k.equals(name)) out.add(v);
        }
        return out;
    }

    @Override
    public String toString() {
        return method + " " + status + " " + url;
    }
}
