package com.ledgerguard.psp.fault.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
public class SimulatedErrorException extends RuntimeException {
    public SimulatedErrorException() {
        super("Simulated provider error");
    }
}