package com.example.user.service;

import lombok.RequiredArgsConstructor;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmailVerificationService {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private static final String EMAIL_VERIFICATION_TOPIC = "user.email.verification";

    @Async
    public void sendVerificationEmail(Long userId, String email) {
        String message = buildVerificationMessage(userId, email);
        kafkaTemplate.send(EMAIL_VERIFICATION_TOPIC, userId.toString(), message);
    }

    private String buildVerificationMessage(Long userId, String email) {
        return String.format("{\"userId\": %d, \"email\": \"%s\"}", userId, email);
    }
}
