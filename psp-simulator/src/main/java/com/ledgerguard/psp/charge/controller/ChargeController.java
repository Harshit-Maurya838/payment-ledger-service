package com.ledgerguard.psp.charge.controller;

import com.ledgerguard.psp.charge.Charge;
import com.ledgerguard.psp.charge.ChargeResponse;
import com.ledgerguard.psp.charge.CreateChargeRequest;
import com.ledgerguard.psp.charge.service.ChargeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import com.ledgerguard.psp.fault.service.FaultInjector;

@RestController
@RequestMapping("/charges")
@RequiredArgsConstructor
public class ChargeController {

    private final ChargeService chargeService;
    private final FaultInjector faultInjector;

    @PostMapping
    public ChargeResponse create(@RequestHeader("Idempotency-Key") String idemKey,
                                 @Valid @RequestBody CreateChargeRequest request) {
        faultInjector.beforeCharge();
        Charge charge = chargeService.charge(idemKey, request);
        faultInjector.afterCharge();
        return ChargeResponse.from(charge);
    }

    @GetMapping("/{id}")
    public Charge get(@PathVariable String id) {
        return chargeService.get(id);
    }
}