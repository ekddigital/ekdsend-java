package com.ekddigital.ekdsend.api;

import com.ekddigital.ekdsend.EKDSend;
import com.ekddigital.ekdsend.exception.EKDSendException;
import com.ekddigital.ekdsend.model.Sms;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * SMS API
 */
public class SmsApi {

    private final EKDSend client;

    public SmsApi(EKDSend client) {
        this.client = client;
    }

    /**
     * Send an SMS
     */
    public Sms send(SendSmsRequest request) throws EKDSendException {
        JsonNode data = client.request("POST", "/sms", request.toMap(), JsonNode.class).path("data");

        Sms sms = new Sms();
        sms.setId(data.path("messageId").asText());
        sms.setStatus(data.path("status").asText().toLowerCase());
        sms.setSegments(data.path("segments").asInt(1));
        sms.setTo(request.to);
        sms.setFrom(request.from);
        sms.setMessage(request.message);
        return sms;
    }

    /**
     * Get an SMS by ID
     */
    public Sms get(String smsId) throws EKDSendException {
        JsonNode response = client.request("GET", "/sms/" + Json.encode(smsId), null, JsonNode.class);
        return toSms(response.path("data"));
    }

    /**
     * List SMS messages with optional filters
     */
    public SmsListResponse list(ListSmsRequest request) throws EKDSendException {
        String query = Json.query("limit", request.limit, "offset", request.offset, "status", request.status,
                "direction", request.direction, "search", request.search);
        JsonNode data = client.request("GET", "/sms" + query, null, JsonNode.class).path("data");
        JsonNode paging = data.path("pagination");

        SmsListResponse out = new SmsListResponse();
        out.setData(Json.list(data.path("messages"), this::toSms));
        out.setTotal(paging.path("total").asInt());
        out.setLimit(paging.path("limit").asInt());
        out.setOffset(paging.path("offset").asInt());
        return out;
    }

    private Sms toSms(JsonNode source) throws EKDSendException {
        ObjectNode node = Json.message(source);
        if (node.path("to").isArray()) {
            node.put("to", node.path("to").path(0).asText());
        }
        return Json.model(client, node, Sms.class);
    }

    /**
     * Request builder for sending SMS
     */
    public static class SendSmsRequest {
        private String to;
        private String from;
        private String message;
        private String kind;
        private String idempotencyKey;

        private SendSmsRequest() {
        }

        public static SendSmsRequest builder() {
            return new SendSmsRequest();
        }

        public SendSmsRequest build() {
            return this;
        }

        public SendSmsRequest to(String to) {
            this.to = to;
            return this;
        }

        public SendSmsRequest from(String from) {
            this.from = from;
            return this;
        }

        public SendSmsRequest message(String message) {
            this.message = message;
            return this;
        }

        /** "transactional" or "marketing" */
        public SendSmsRequest kind(String kind) {
            this.kind = kind;
            return this;
        }

        /** Stops a repeat of the same send */
        public SendSmsRequest idempotencyKey(String idempotencyKey) {
            this.idempotencyKey = idempotencyKey;
            return this;
        }

        Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            if (to != null)
                map.put("to", to);
            if (from != null)
                map.put("from", from);
            if (message != null)
                map.put("message", message);
            if (kind != null)
                map.put("kind", kind);
            if (idempotencyKey != null)
                map.put("idempotencyKey", idempotencyKey);
            return map;
        }
    }

    /**
     * Request for listing SMS messages
     */
    public static class ListSmsRequest {
        private Integer limit;
        private Integer offset;
        private String status;
        private String direction;
        private String search;

        private ListSmsRequest() {
        }

        public static ListSmsRequest builder() {
            return new ListSmsRequest();
        }

        public ListSmsRequest build() {
            return this;
        }

        public ListSmsRequest limit(int limit) {
            this.limit = limit;
            return this;
        }

        public ListSmsRequest offset(int offset) {
            this.offset = offset;
            return this;
        }

        public ListSmsRequest direction(String direction) {
            this.direction = direction;
            return this;
        }

        public ListSmsRequest search(String search) {
            this.search = search;
            return this;
        }

        public ListSmsRequest status(String status) {
            this.status = status;
            return this;
        }
    }

    /**
     * Response for listing SMS messages
     */
    public static class SmsListResponse {
        private List<Sms> data;
        private int total;
        private int limit;
        private int offset;

        public List<Sms> getData() {
            return data;
        }

        public void setData(List<Sms> data) {
            this.data = data;
        }

        public int getTotal() {
            return total;
        }

        public void setTotal(int total) {
            this.total = total;
        }

        public int getLimit() {
            return limit;
        }

        public void setLimit(int limit) {
            this.limit = limit;
        }

        public int getOffset() {
            return offset;
        }

        public void setOffset(int offset) {
            this.offset = offset;
        }

        public boolean hasMore() {
            return (offset + limit) < total;
        }
    }
}
