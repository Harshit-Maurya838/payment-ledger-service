package com.ledgerguard.psp.fault.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.GATEWAY_TIMEOUT)
public class SimulatedTimeoutException extends RuntimeException {
    public SimulatedTimeoutException() {
        super("Simulated provider timeout");
    }
}