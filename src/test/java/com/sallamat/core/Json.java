package com.sallamat.core;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.node.MissingNode;

/** Jackson helpers */
public final class Json {

    private Json() {}

    public static final ObjectMapper MAPPER = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

    /** JSON ➜ JsonNode (لو مش JSON بيرجّع null) */
    public static JsonNode parse(String text) {
        if (text == null || text.isBlank()) return null;
        try {
            return MAPPER.readTree(text);
        } catch (Exception e) {
            return null;
        }
    }

    public static String pretty(JsonNode node) {
        try {
            return MAPPER.writerWithDefaultPrettyPrinter().writeValueAsString(node);
        } catch (Exception e) {
            return String.valueOf(node);
        }
    }

    public static String compact(Object value) {
        try {
            return new ObjectMapper().writeValueAsString(value);
        } catch (Exception e) {
            return String.valueOf(value);
        }
    }

    /** body.data.data ?? body.data ?? [] – شكل الـ lists في API سلامات */
    public static JsonNode listOf(JsonNode body) {
        if (body == null) return MissingNode.getInstance();
        JsonNode inner = body.path("data").path("data");
        if (inner.isArray()) return inner;
        JsonNode data = body.path("data");
        if (data.isArray()) return data;
        return Json.MAPPER.createArrayNode();
    }

    /** نص الحقل (أو "" لو null / مش موجود) */
    public static String text(JsonNode node, String field) {
        JsonNode v = node == null ? null : node.get(field);
        return v == null || v.isNull() ? "" : v.asText();
    }
}
