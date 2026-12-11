package com.ledgerguard.psp.settlement.service;

import com.ledgerguard.psp.charge.Charge;
import com.ledgerguard.psp.charge.ChargeStatus;
import com.ledgerguard.psp.charge.service.ChargeService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Comparator;

@Service
public class SettlementService {

    private static final String HEADER = "chargeId,amount,currency,fee,status";
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final ChargeService chargeService;
    private final BigDecimal feePercent;

    public SettlementService(ChargeService chargeService,
                             @Value("${psp.settlement.fee-percent:2.0}") BigDecimal feePercent) {
        this.chargeService = chargeService;
        this.feePercent = feePercent;
    }

    // One line per charge created on this UTC day, SUCCEEDED and FAILED, oldest first.
    public String csv(LocalDate date) {
        StringBuilder out = new StringBuilder(HEADER).append('\n');
        chargeService.all().stream()
                .filter(c -> c.createdAt().atZone(ZoneOffset.UTC).toLocalDate().equals(date))
                .sorted(Comparator.comparing(Charge::createdAt))
                .forEach(c -> out.append(c.chargeId()).append(',')
                        .append(rupees(c.amount())).append(',')
                        .append(c.currency()).append(',')
                        .append(rupees(fee(c))).append(',')
                        .append(c.status()).append('\n'));
        return out.toString();
    }

    // Fee is computed in paise and rounded down to a whole paisa; failed charges pay none.
    private long fee(Charge charge) {
        if (charge.status() != ChargeStatus.SUCCEEDED) {
            return 0;
        }
        return BigDecimal.valueOf(charge.amount())
                .multiply(feePercent)
                .divide(HUNDRED, 0, RoundingMode.DOWN)
                .longValueExact();
    }

    private static String rupees(long paise) {
        return BigDecimal.valueOf(paise, 2).toPlainString();
    }
}
