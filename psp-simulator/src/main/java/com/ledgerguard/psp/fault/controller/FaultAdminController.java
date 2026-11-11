package com.ledgerguard.psp.fault.controller;

import com.ledgerguard.psp.fault.FaultConfig;
import com.ledgerguard.psp.fault.service.FaultInjector;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin/faults")
@RequiredArgsConstructor
public class FaultAdminController {

    private final FaultInjector faultInjector;

    @GetMapping
    public FaultConfig get() {
        return faultInjector.get();
    }

    @PostMapping
    public FaultConfig set(@Valid @RequestBody FaultConfig config) {
        faultInjector.set(config);
        return faultInjector.get();
    }
}