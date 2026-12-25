package com.ekddigital.ekdsend.api;

import com.ekddigital.ekdsend.EKDSend;
import com.ekddigital.ekdsend.exception.EKDSendException;
import com.ekddigital.ekdsend.model.Email;
import com.fasterxml.jackson.databind.JsonNode;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Emails API
 */
public class EmailsApi {

    private final EKDSend client;

    public EmailsApi(EKDSend client) {
        this.client = client;
    }

    /**
     * Send an email (POST /send). The returned email has status "queued".
     */
    public Email send(SendEmailRequest request) throws EKDSendException {
        JsonNode response = client.request("POST", "/send", request.toMap(), JsonNode.class);

        Email email = new Email();
        email.setId(response.path("messageId").asText());
        email.setStatus("queued");
        email.setFrom(request.from);
        email.setTo(request.to);
        email.setSubject(request.subject);
        if (response.hasNonNull("queuedAt")) {
            email.setCreatedAt(Instant.parse(response.get("queuedAt").asText()));
        }
        return email;
    }

    /**
     * Get an email by ID
     */
    public Email get(String emailId) throws EKDSendException {
        JsonNode response = client.request("GET", "/messages/" + Json.encode(emailId), null, JsonNode.class);
        return Json.model(client, Json.message(response.path("data")), Email.class);
    }

    /**
     * List emails with optional filters
     */
    public EmailsListResponse list(ListEmailsRequest request) throws EKDSendException {
        String query = Json.query("channel", "email", "page", request.page, "limit", request.limit,
                "status", request.status, "from", request.from, "to", request.to, "search", request.search);
        JsonNode data = client.request("GET", "/messages" + query, null, JsonNode.class).path("data");
        JsonNode paging = data.path("pagination");

        EmailsListResponse out = new EmailsListResponse();
        out.setData(Json.list(data.path("messages"),
                item -> Json.model(client, Json.message(item), Email.class)));
        out.setTotal(paging.path("total").asInt());
        out.setLimit(paging.path("limit").asInt());
        out.setOffset((paging.path("page").asInt() - 1) * out.getLimit());
        return out;
    }

    /**
     * Request builder for sending an email
     */
    public static class SendEmailRequest {
        private String from;
        private List<String> to;
        private String subject;
        private String html;
        private String text;
        private List<String> cc;
        private List<String> bcc;
        private String replyTo;
        private String template;
        private Map<String, Object> templateData;
        private List<Map<String, String>> attachments = new ArrayList<>();

        private SendEmailRequest() {
        }

        public static SendEmailRequest builder() {
            return new SendEmailRequest();
        }

        public SendEmailRequest build() {
            return this;
        }

        public SendEmailRequest from(String from) {
            this.from = from;
            return this;
        }

        public SendEmailRequest to(List<String> to) {
            this.to = to;
            return this;
        }

        public SendEmailRequest to(String... to) {
            this.to = List.of(to);
            return this;
        }

        public SendEmailRequest subject(String subject) {
            this.subject = subject;
            return this;
        }

        public SendEmailRequest html(String html) {
            this.html = html;
            return this;
        }

        public SendEmailRequest text(String text) {
            this.text = text;
            return this;
        }

        public SendEmailRequest cc(List<String> cc) {
            this.cc = cc;
            return this;
        }

        public SendEmailRequest bcc(List<String> bcc) {
            this.bcc = bcc;
            return this;
        }

        public SendEmailRequest replyTo(String replyTo) {
            this.replyTo = replyTo;
            return this;
        }

        /** Name of a built-in template */
        public SendEmailRequest template(String template, Map<String, Object> data) {
            this.template = template;
            this.templateData = data;
            return this;
        }

        /** Add a file; content is base64 */
        public SendEmailRequest attachment(String filename, String content, String contentType) {
            this.attachments.add(Map.of("filename", filename, "content", content, "contentType", contentType));
            return this;
        }

        Map<String, Object> toMap() {
            Map<String, Object> map = new HashMap<>();
            map.put("type", "email");
            put(map, "from", from);
            put(map, "to", to);
            put(map, "subject", subject);
            put(map, "html", html);
            put(map, "text", text);
            // The server requires html or body; text alone is sent as the body
            if (html == null && template == null) {
                put(map, "body", text);
            }
            put(map, "cc", cc);
            put(map, "bcc", bcc);
            put(map, "replyTo", replyTo);
            put(map, "template", template);
            put(map, "templateData", templateData);
            if (!attachments.isEmpty()) {
                map.put("attachments", attachments);
            }
            return map;
        }

        private static void put(Map<String, Object> map, String name, Object value) {
            if (value != null) {
                map.put(name, value);
            }
        }
    }

    /**
     * Request for listing emails
     */
    public static class ListEmailsRequest {
        private Integer page;
        private Integer limit;
        private String status;
        private String from;
        private String to;
        private String search;

        private ListEmailsRequest() {
        }

        public static ListEmailsRequest builder() {
            return new ListEmailsRequest();
        }

        public ListEmailsRequest build() {
            return this;
        }

        public ListEmailsRequest limit(int limit) {
            this.limit = limit;
            return this;
        }

        public ListEmailsRequest page(int page) {
            this.page = page;
            return this;
        }

        public ListEmailsRequest from(String from) {
            this.from = from;
            return this;
        }

        public ListEmailsRequest to(String to) {
            this.to = to;
            return this;
        }

        public ListEmailsRequest search(String search) {
            this.search = search;
            return this;
        }

        public ListEmailsRequest status(String status) {
            this.status = status;
            return this;
        }
    }

    /**
     * Response for listing emails
     */
    public static class EmailsListResponse {
        private List<Email> data;
        private int total;
        private int limit;
        private int offset;

        public List<Email> getData() {
            return data;
        }

        public void setData(List<Email> data) {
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
