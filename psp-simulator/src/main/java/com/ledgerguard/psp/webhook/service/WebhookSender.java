package com.ledgerguard.psp.webhook.service;

import com.ledgerguard.psp.charge.Charge;
import com.ledgerguard.psp.fault.service.FaultInjector;
import com.ledgerguard.psp.webhook.WebhookEvent;
import com.ledgerguard.psp.webhook.WebhookSigner;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.ObjectMapper;

import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;

@Service
@Slf4j
public class WebhookSender {

    private static final long NORMAL_DELAY_MS = 200;
    private static final long LATE_MIN_MS = 3_000;
    private static final long LATE_MAX_MS = 10_000;
    private static final long[] RETRY_BACKOFF_MS = {1_000, 2_000, 4_000};

    private final FaultInjector faultInjector;
    private final ObjectMapper objectMapper;
    private final RestClient restClient;
    private final String url;
    private final String secret;

    public WebhookSender(FaultInjector faultInjector,
                         ObjectMapper objectMapper,
                         @Value("${psp.webhook.url}") String url,
                         @Value("${psp.webhook.secret}") String secret) {
        this.faultInjector = faultInjector;
        this.objectMapper = objectMapper;
        this.url = url;
        this.secret = secret;

        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(2));
        requestFactory.setReadTimeout(Duration.ofSeconds(5));
        this.restClient = RestClient.builder().requestFactory(requestFactory).build();
    }

    // Called once per NEW charge. Delivery runs on a background virtual thread.
    public void send(Charge charge) {
        WebhookEvent event = WebhookEvent.from(charge);
        String body = objectMapper.writeValueAsString(event);
        String signature = WebhookSigner.sign(secret, body);

        long delay = faultInjector.shouldDelayWebhook()
                ? ThreadLocalRandom.current().nextLong(LATE_MIN_MS, LATE_MAX_MS + 1)
                : NORMAL_DELAY_MS;

        schedule(event.eventId(), body, signature, delay);
        if (faultInjector.shouldDuplicateWebhook()) {
            // Same event (same eventId and signature) delivered a second time.
            schedule(event.eventId(), body, signature, delay);
        }
    }

    private void schedule(String eventId, String body, String signature, long delayMs) {
        Thread.ofVirtual().start(() -> {
            sleep(delayMs);
            deliver(eventId, body, signature);
        });
    }

    private void deliver(String eventId, String body, String signature) {
        int maxAttempts = RETRY_BACKOFF_MS.length + 1;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                restClient.post()
                        .uri(url)
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Signature", signature)
                        .body(body)
                        .retrieve()
                        .toBodilessEntity();
                log.info("Webhook {} delivered (attempt {})", eventId, attempt);
                return;
            } catch (RestClientException e) {
                log.warn("Webhook {} attempt {} failed: {}", eventId, attempt, e.getMessage());
            }
            if (attempt < maxAttempts) {
                sleep(RETRY_BACKOFF_MS[attempt - 1]);
            }
        }
        log.error("Webhook {} gave up after {} attempts", eventId, maxAttempts);
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}