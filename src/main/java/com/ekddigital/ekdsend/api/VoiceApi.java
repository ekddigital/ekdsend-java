package com.ekddigital.ekdsend.api;

import com.ekddigital.ekdsend.EKDSend;
import com.ekddigital.ekdsend.exception.EKDSendException;
import com.ekddigital.ekdsend.model.VoiceCall;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Voice API
 */
public class VoiceApi {

    private final EKDSend client;

    public VoiceApi(EKDSend client) {
        this.client = client;
    }

    /**
     * Place a voice call. Set message or audioUrl.
     */
    public VoiceCall create(CreateCallRequest request) throws EKDSendException {
        return toCall(client.request("POST", "/calls", request.toMap(), JsonNode.class));
    }

    /**
     * Get a call by ID
     */
    public VoiceCall get(String callId) throws EKDSendException {
        return toCall(client.request("GET", "/calls/" + Json.encode(callId), null, JsonNode.class));
    }

    /**
     * List calls with optional filters
     */
    public CallListResponse list(ListCallsRequest request) throws EKDSendException {
        String query = Json.query("page", request.page, "limit", request.limit, "status", request.status,
                "direction", request.direction, "start", request.start, "end", request.end);
        JsonNode response = client.request("GET", "/calls" + query, null, JsonNode.class);
        JsonNode paging = response.path("pagination");

        CallListResponse out = new CallListResponse();
        out.setData(Json.list(response.path("data"), this::toCall));
        out.setTotal(paging.path("total").asInt());
        out.setLimit(paging.path("limit").asInt());
        out.setOffset((paging.path("page").asInt() - 1) * out.getLimit());
        return out;
    }

    /**
     * Cancel a call that has not been dialled yet
     */
    public void cancel(String callId) throws EKDSendException {
        client.request("DELETE", "/voice/" + Json.encode(callId), null, JsonNode.class);
    }

    private VoiceCall toCall(JsonNode node) throws EKDSendException {
        return Json.model(client, (ObjectNode) node, VoiceCall.class);
    }

    /**
     * Request builder for creating a call
     */
    public static class CreateCallRequest {
        private String to;
        private String from;
        private String message;
        private String audioUrl;

        private CreateCallRequest() {
        }

        public static CreateCallRequest builder() {
            return new CreateCallRequest();
        }

        public CreateCallRequest build() {
            return this;
        }

        public CreateCallRequest to(String to) {
            this.to = to;
            return this;
        }

        public CreateCallRequest from(String from) {
            this.from = from;
            return this;
        }

        /** Text read out to the person */
        public CreateCallRequest message(String message) {
            this.message = message;
            return this;
        }

        /** Audio file to play instead of message */
        public CreateCallRequest audioUrl(String audioUrl) {
            this.audioUrl = audioUrl;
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
            if (audioUrl != null)
                map.put("audioUrl", audioUrl);
            return map;
        }
    }

    /**
     * Request for listing calls
     */
    public static class ListCallsRequest {
        private Integer page;
        private Integer limit;
        private String status;
        private String direction;
        private String start;
        private String end;

        private ListCallsRequest() {
        }

        public static ListCallsRequest builder() {
            return new ListCallsRequest();
        }

        public ListCallsRequest build() {
            return this;
        }

        public ListCallsRequest limit(int limit) {
            this.limit = limit;
            return this;
        }

        public ListCallsRequest page(int page) {
            this.page = page;
            return this;
        }

        public ListCallsRequest direction(String direction) {
            this.direction = direction;
            return this;
        }

        public ListCallsRequest start(String start) {
            this.start = start;
            return this;
        }

        public ListCallsRequest end(String end) {
            this.end = end;
            return this;
        }

        public ListCallsRequest status(String status) {
            this.status = status;
            return this;
        }
    }

    /**
     * Response for listing calls
     */
    public static class CallListResponse {
        private List<VoiceCall> data;
        private int total;
        private int limit;
        private int offset;

        public List<VoiceCall> getData() {
            return data;
        }

        public void setData(List<VoiceCall> data) {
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
