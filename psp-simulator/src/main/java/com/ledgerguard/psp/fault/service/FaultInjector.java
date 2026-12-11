package com.ledgerguard.psp.fault.service;

import com.ledgerguard.psp.fault.FaultConfig;
import com.ledgerguard.psp.fault.exception.SimulatedErrorException;
import com.ledgerguard.psp.fault.exception.SimulatedTimeoutException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicReference;

@Service
public class FaultInjector {

    private static final long HANG_MS = 10_000;
    private static final long MIN_DELAY_MS = 100;
    private static final long MAX_DELAY_MS = 1_500;

    private final AtomicReference<FaultConfig> config;

    public FaultInjector(@Value("${psp.faults.delay-rate:0.0}") double delayRate,
                         @Value("${psp.faults.error-rate:0.0}") double errorRate,
                         @Value("${psp.faults.timeout-rate:0.0}") double timeoutRate,
                         @Value("${psp.faults.drop-rate:0.0}") double dropRate,
                         @Value("${psp.faults.decline-rate:0.0}") double declineRate,
                         @Value("${psp.faults.webhook-duplicate-rate:0.0}") double webhookDuplicateRate,
                         @Value("${psp.faults.webhook-late-rate:0.0}") double webhookLateRate) {
        this.config = new AtomicReference<>(new FaultConfig(
                delayRate, errorRate, timeoutRate, dropRate, declineRate,
                webhookDuplicateRate, webhookLateRate));
    }

    public boolean shouldDuplicateWebhook() {
        return roll(config.get().webhookDuplicateRate());
    }

    public boolean shouldDelayWebhook() {
        return roll(config.get().webhookLateRate());
    }

    public FaultConfig get() {
        return config.get();
    }

    public void set(FaultConfig newConfig) {
        config.set(newConfig);
    }

    // Runs before the charge is created: delay, HTTP 500, or a hang with no charge.
    public void beforeCharge() {
        FaultConfig c = config.get();
        if (roll(c.delayRate())) {
            sleep(ThreadLocalRandom.current().nextLong(MIN_DELAY_MS, MAX_DELAY_MS + 1));
        }
        if (roll(c.errorRate())) {
            throw new SimulatedErrorException();
        }
        if (roll(c.timeoutRate())) {
            sleep(HANG_MS);
            throw new SimulatedTimeoutException();
        }
    }

    // Decides whether a NEW charge is declined (status FAILED).
    public boolean shouldDecline() {
        return roll(config.get().declineRate());
    }

    // Runs after the charge is stored: the charge exists, but the response arrives too late.
    public void afterCharge() {
        if (roll(config.get().dropRate())) {
            sleep(HANG_MS);
        }
    }

    private static boolean roll(double rate) {
        return ThreadLocalRandom.current().nextDouble() < rate;
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}