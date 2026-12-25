package com.ekddigital.ekdsend;

import com.ekddigital.ekdsend.api.EmailsApi.SendEmailRequest;
import com.ekddigital.ekdsend.api.SmsApi.SendSmsRequest;
import com.ekddigital.ekdsend.api.VoiceApi.CreateCallRequest;
import com.ekddigital.ekdsend.exception.EKDSendException;
import com.ekddigital.ekdsend.exception.ValidationException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

/** A local mock server answers every request: nothing leaves the machine. */
class EKDSendTest {

    private final ObjectMapper json = new ObjectMapper();
    private MockWebServer server;
    private EKDSend client;

    @BeforeEach
    void start() throws IOException {
        server = new MockWebServer();
        server.start();
        client = EKDSend.builder("ek_test_abc").baseUrl(server.url("/api/v1").toString()).build();
    }

    @AfterEach
    void stop() throws IOException {
        server.shutdown();
    }

    private void reply(int status, String body) {
        server.enqueue(new MockResponse().setResponseCode(status).setBody(body));
    }

    @Test
    void defaultBaseUrl() {
        assertEquals("https://es.ekddigital.com/api/v1", EKDSend.DEFAULT_BASE_URL);
    }

    @Test
    void sendEmailUsesSendRoute() throws Exception {
        reply(202, "{\"messageId\":\"m1\",\"queuedAt\":\"2026-12-25T10:00:00.000Z\"}");
        var email = client.emails().send(SendEmailRequest.builder()
                .from("a@example.com").to("b@example.com").subject("Hi")
                .html("<p>x</p>").replyTo("c@example.com"));

        RecordedRequest request = server.takeRequest();
        assertEquals("POST /api/v1/send HTTP/1.1", request.getRequestLine());
        JsonNode body = json.readTree(request.getBody().readUtf8());
        assertEquals("email", body.get("type").asText());
        assertEquals("b@example.com", body.get("to").get(0).asText());
        assertEquals("c@example.com", body.get("replyTo").asText());
        assertEquals("m1", email.getId());
    }

    @Test
    void getEmailReadsMessages() throws Exception {
        reply(200, "{\"data\":{\"id\":\"m1\",\"status\":\"SENT\",\"to\":[\"b@example.com\"],"
                + "\"timestamps\":{\"created\":\"2026-12-25T10:00:00Z\"}}}");
        var email = client.emails().get("m1");

        assertEquals("/api/v1/messages/m1", server.takeRequest().getPath());
        assertEquals("sent", email.getStatus());
        assertNotNull(email.getCreatedAt());
    }

    @Test
    void smsAndCallRoutes() throws Exception {
        reply(200, "{\"data\":{\"messageId\":\"s1\",\"status\":\"QUEUED\",\"segments\":1}}");
        reply(201, "{\"id\":\"c1\",\"status\":\"queued\"}");

        client.sms().send(SendSmsRequest.builder().to("+231770000000").message("hi"));
        client.calls().create(CreateCallRequest.builder().to("+231770000000").message("hi"));

        assertEquals("/api/v1/sms", server.takeRequest().getPath());
        assertEquals("/api/v1/calls", server.takeRequest().getPath());
    }

    @Test
    void stringErrorShape() {
        reply(400, "{\"success\":false,\"error\":\"Bad sender\"}");
        var error = assertThrows(ValidationException.class,
                () -> client.sms().send(SendSmsRequest.builder().to("+1").message("hi")));
        assertEquals("Bad sender", error.getMessage());
    }

    @Test
    void failedSendIsNotRepeated() {
        reply(503, "{}");
        assertThrows(EKDSendException.class,
                () -> client.emails().send(SendEmailRequest.builder().to("b@example.com").subject("Hi").text("x")));
        assertEquals(1, server.getRequestCount());
    }
}
