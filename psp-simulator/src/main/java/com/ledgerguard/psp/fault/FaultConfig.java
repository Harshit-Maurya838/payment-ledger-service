package com.ledgerguard.psp.fault;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;

public record FaultConfig(
        @DecimalMin("0.0") @DecimalMax("1.0") Double delayRate,
        @DecimalMin("0.0") @DecimalMax("1.0") Double errorRate,
        @DecimalMin("0.0") @DecimalMax("1.0") Double timeoutRate,
        @DecimalMin("0.0") @DecimalMax("1.0") Double dropRate,
        @DecimalMin("0.0") @DecimalMax("1.0") Double declineRate){

    public FaultConfig {
        delayRate = orZero(delayRate);
        errorRate = orZero(errorRate);
        timeoutRate = orZero(timeoutRate);
        dropRate = orZero(dropRate);
        declineRate = orZero(declineRate);
    }

    private static Double orZero(Double value) {
        return value == null ? 0.0 : value;
    }
}