package com.futuretech.shared.infrastructure.email;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Component
@Profile("dev")
public class DevEmailCapture {

    private static final Logger log = LoggerFactory.getLogger(DevEmailCapture.class);

    private final CopyOnWriteArrayList<CapturedEmail> emails = new CopyOnWriteArrayList<>();

    public void capture(String to, String subject, String body) {
        CapturedEmail email = new CapturedEmail(
                LocalDateTime.now(), to, subject, body);
        emails.add(email);
        log.warn("=== DEV EMAIL CAPTURED === To: {} | Subject: {}", to, subject);
        log.warn("=== DEV EMAIL BODY ===\n{}", body);
        log.warn("=== View all captured emails at: http://localhost:8080/dev/emails ===");
    }

    public List<CapturedEmail> getAll() {
        return List.copyOf(emails);
    }

    public CapturedEmail getLatest() {
        return emails.isEmpty() ? null : emails.get(emails.size() - 1);
    }

    public void clear() {
        emails.clear();
    }

    public record CapturedEmail(LocalDateTime timestamp, String to, String subject, String body) {}
}
