package com.ledgerguard.psp.webhook;

import com.ledgerguard.psp.charge.Charge;
import com.ledgerguard.psp.charge.ChargeStatus;

import java.time.Instant;
import java.util.UUID;

public record WebhookEvent(String eventId, String type, String chargeId, UUID paymentId,
                           long amount, String currency, Instant createdAt) {

    public static WebhookEvent from(Charge charge) {
        String type = charge.status() == ChargeStatus.SUCCEEDED ? "charge.succeeded" : "charge.failed";
        return new WebhookEvent("evt_" + UUID.randomUUID(), type, charge.chargeId(), charge.paymentId(),
                charge.amount(), charge.currency(), Instant.now());
    }
}