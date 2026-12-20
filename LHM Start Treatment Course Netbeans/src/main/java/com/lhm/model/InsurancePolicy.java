package com.lhm.model;

import static com.lhm.ocl.Ocl.inv;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

public class InsurancePolicy {

    private final String number;
    private final String insurer;
    private final BigDecimal coverageRatio;
    private final BigDecimal excess;
    private final LocalDate expiry;
    private final Map<String, BigDecimal> surcharges;

    public InsurancePolicy(String number, String insurer, BigDecimal coverageRatio, BigDecimal excess,
                           LocalDate expiry, Map<String, BigDecimal> surcharges) {
        inv(coverageRatio.signum() > 0 && coverageRatio.compareTo(BigDecimal.ONE) <= 0,
                "ValidCoverageRatio", "Coverage ratio must be in (0, 1]");
        inv(excess.signum() >= 0, "NonNegativeExcess", "Excess cannot be negative");
        this.number = number;
        this.insurer = insurer;
        this.coverageRatio = coverageRatio;
        this.excess = excess;
        this.expiry = expiry;
        this.surcharges = Map.copyOf(surcharges);
    }

    public String getNumber() { return number; }
    public String getInsurer() { return insurer; }
    public BigDecimal getCoverageRatio() { return coverageRatio; }
    public BigDecimal getExcess() { return excess; }
    public LocalDate getExpiry() { return expiry; }
    public Map<String, BigDecimal> getSurcharges() { return surcharges; }

    public boolean isInDate(LocalDate on) {
        return !expiry.isBefore(on);
    }
}
