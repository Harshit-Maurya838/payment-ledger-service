package com.ledgerguard.psp.settlement.controller;

import com.ledgerguard.psp.settlement.service.SettlementService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

// No FaultInjector here: settlement files are never faulted.
@RestController
@RequestMapping("/settlements")
@RequiredArgsConstructor
public class SettlementController {

    private final SettlementService settlementService;

    // An invalid date fails conversion and Spring answers 400.
    @GetMapping("/{date}.csv")
    public ResponseEntity<String> csv(@PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("text/csv"))
                .body(settlementService.csv(date));
    }
}
