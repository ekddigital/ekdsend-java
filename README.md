# EKDSend Java SDK

![Preview of ekdsend-java](docs/preview.webp)

Official Java SDK for the EKDSend API - Send emails, SMS, and voice calls with ease.

[![Maven Central](https://img.shields.io/maven-central/v/com.ekddigital/ekdsend-java)](https://search.maven.org/artifact/com.ekddigital/ekdsend-java)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)

## Requirements

- Java 17 or later
- Maven or Gradle

## Installation

### Maven

```xml
<dependency>
    <groupId>com.ekddigital</groupId>
    <artifactId>ekdsend-java</artifactId>
    <version>1.1.0</version>
</dependency>
```

### Gradle

```groovy
implementation 'com.ekddigital:ekdsend-java:1.1.0'
```

## Quick Start

```java
import com.ekddigital.ekdsend.EKDSend;
import com.ekddigital.ekdsend.model.Email;
import com.ekddigital.ekdsend.api.EmailsApi.SendEmailRequest;

public class Example {
    public static void main(String[] args) {
        // Initialize the client
        EKDSend client = EKDSend.builder("ek_live_xxxxxxxxxxxxx").build();
        
        try {
            // Send an email
            Email email = client.emails().send(SendEmailRequest.builder()
                .from("hello@yourdomain.com")
                .to("user@example.com")
                .subject("Hello from EKDSend!")
                .html("<h1>Welcome!</h1><p>Thanks for signing up.</p>")
                .build());
            
            System.out.println("Email sent! ID: " + email.getId());
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
```

## Configuration

```java
import com.ekddigital.ekdsend.EKDSend;
import java.time.Duration;

EKDSend client = EKDSend.builder("ek_live_xxxxxxxxxxxxx")
    .baseUrl("https://es.ekddigital.com/api/v1")  // Custom base URL
    .timeout(Duration.ofSeconds(60))         // Request timeout
    .maxRetries(5)                           // Max retry attempts
    .debug(true)                             // Enable debug logging
    .build();
```

## Email API

The sender must be a plain address (no display name) on a domain you have verified.

### Send an Email

```java
Email email = client.emails().send(SendEmailRequest.builder()
    .from("hello@yourdomain.com")
    .to(List.of("user@example.com", "another@example.com"))
    .subject("Welcome to our platform")
    .html("<h1>Welcome!</h1><p>Thanks for joining.</p>")
    .text("Welcome! Thanks for joining.")
    .cc(List.of("cc@example.com"))
    .bcc(List.of("bcc@example.com"))
    .replyTo("support@yourdomain.com")
    .attachment("report.pdf", base64Content, "application/pdf")
    .build());
```

### Get and List Emails

```java
Email one = client.emails().get(email.getId());

EmailsListResponse page = client.emails().list(ListEmailsRequest.builder()
    .page(1)
    .limit(20)
    .status("delivered")
    .build());
```

## SMS API

```java
Sms sms = client.sms().send(SendSmsRequest.builder()
    .to("+231770000000")
    .message("Your verification code is 123456")
    .build());

client.sms().get(sms.getId());
client.sms().list(ListSmsRequest.builder().limit(50).offset(0).build());
```

Optional on send: `from`, `kind` (`"transactional"` or `"marketing"`), `idempotencyKey`.

## Voice API

```java
VoiceCall call = client.calls().create(CreateCallRequest.builder()
    .to("+231770000000")
    .message("Hello! This is an automated call from EKDSend.")
    .build());

client.calls().get(call.getId());
client.calls().list(ListCallsRequest.builder().page(1).limit(20).build());

// Only works while the call is still queued
client.calls().cancel(call.getId());
```

Use `.audioUrl(...)` to play a file instead of reading text.

Scheduling, tags, custom headers and call recording are not offered by the API.

Sends are never repeated after a timeout or server error, so a message is not sent twice.

## Error Handling

```java
import com.ekddigital.ekdsend.exception.*;

try {
    Email email = client.emails().send(SendEmailRequest.builder()
        .from("hello@yourdomain.com")
        .to("user@example.com")
        .subject("Hello!")
        .html("<h1>Welcome!</h1>")
        .build());
} catch (AuthenticationException e) {
    System.err.println("Invalid API key: " + e.getMessage());
} catch (ValidationException e) {
    System.err.println("Validation error: " + e.getMessage());
    System.err.println("Details: " + e.getErrors());
} catch (RateLimitException e) {
    System.err.println("Rate limited. Retry after: " + e.getRetryAfter() + " seconds");
} catch (NotFoundException e) {
    System.err.println("Resource not found: " + e.getMessage());
} catch (EKDSendException e) {
    System.err.println("API error: " + e.getMessage());
    System.err.println("Status code: " + e.getStatusCode());
    System.err.println("Request ID: " + e.getRequestId());
}
```

## Exception Types

| Exception | HTTP Code | Description |
|-----------|-----------|-------------|
| `AuthenticationException` | 401 | Invalid or missing API key |
| `ValidationException` | 400 | Invalid request parameters |
| `RateLimitException` | 429 | Rate limit exceeded |
| `NotFoundException` | 404 | Resource not found |
| `EKDSendException` | Various | General API error |

## Thread Safety

The `EKDSend` client is thread-safe and can be shared across multiple threads. It's recommended to create a single instance and reuse it throughout your application.

```java
// Create once, reuse everywhere
public class EKDSendService {
    private static final EKDSend client = EKDSend.builder(
        System.getenv("EKDSEND_API_KEY")
    ).build();
    
    public static EKDSend getClient() {
        return client;
    }
}
```

## Spring Boot Integration

```java
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class EKDSendConfig {
    
    @Bean
    public EKDSend ekdSendClient() {
        return EKDSend.builder(System.getenv("EKDSEND_API_KEY"))
            .debug(Boolean.parseBoolean(System.getenv("EKDSEND_DEBUG")))
            .build();
    }
}
```

```java
import org.springframework.stereotype.Service;

@Service
public class NotificationService {
    
    private final EKDSend ekdSend;
    
    public NotificationService(EKDSend ekdSend) {
        this.ekdSend = ekdSend;
    }
    
    public void sendWelcomeEmail(String email, String name) throws EKDSendException {
        ekdSend.emails().send(SendEmailRequest.builder()
            .from("hello@yourdomain.com")
            .to(email)
            .subject("Welcome, " + name + "!")
            .html("<h1>Welcome to our platform!</h1>")
            .build());
    }
}
```

## License

MIT License - see [LICENSE](LICENSE) for details.
