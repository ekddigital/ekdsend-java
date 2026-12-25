package com.ekddigital.ekdsend.api;

import com.ekddigital.ekdsend.EKDSend;
import com.ekddigital.ekdsend.exception.EKDSendException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Turns API JSON into the SDK models. */
final class Json {

    private Json() {
    }

    static <T> T model(EKDSend client, ObjectNode node, Class<T> type) throws EKDSendException {
        try {
            return client.getObjectMapper().treeToValue(node, type);
        } catch (Exception e) {
            throw new EKDSendException("Unexpected response: " + e.getMessage(), 0, "PARSE_ERROR", null);
        }
    }

    /** A stored email or text, with the field names the models use. */
    static ObjectNode message(JsonNode source) {
        ObjectNode node = ((ObjectNode) source).deepCopy();
        node.put("status", node.path("status").asText().toLowerCase());
        JsonNode times = node.path("timestamps");
        copy(node, "createdAt", times.path("created"));
        copy(node, "sentAt", times.path("sent"));
        copy(node, "deliveredAt", times.path("delivered"));
        copy(node, "bouncedAt", times.path("bounced"));
        copy(node, "html", node.path("htmlBody"));
        copy(node, "text", node.path("textBody"));
        return node;
    }

    private static void copy(ObjectNode node, String name, JsonNode value) {
        if (!value.isMissingNode() && !value.isNull()) {
            node.set(name, value);
        }
    }

    interface Mapper<T> {
        T apply(JsonNode node) throws EKDSendException;
    }

    static <T> List<T> list(JsonNode array, Mapper<T> mapper) throws EKDSendException {
        List<T> out = new ArrayList<>();
        for (JsonNode item : array) {
            out.add(mapper.apply(item));
        }
        return out;
    }

    static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    /** "name=value" pairs for the values that are set. */
    static String query(Object... pairs) {
        List<String> parts = new ArrayList<>();
        for (int i = 0; i < pairs.length; i += 2) {
            if (pairs[i + 1] != null) {
                parts.add(pairs[i] + "=" + encode(pairs[i + 1].toString()));
            }
        }
        return parts.isEmpty() ? "" : "?" + String.join("&", parts);
    }
}
