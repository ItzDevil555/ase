package com.lhm.model;

import static com.lhm.ocl.Ocl.inv;
import static com.lhm.ocl.Ocl.post;
import static com.lhm.ocl.Ocl.pre;

import java.math.BigDecimal;
import java.util.Map;

/** Amounts never change after creation. Only the status moves, once, from PROPOSED. */
public class CostEstimate {

    private final int version;
    private final BigDecimal amount;
    private final BigDecimal insurerShare;
    private final BigDecimal patientShare;
    private final Map<String, BigDecimal> breakdown;
    private final String note;
    private EstimateStatus status = EstimateStatus.PROPOSED;

    public CostEstimate(int version, BigDecimal amount, BigDecimal insurerShare, BigDecimal patientShare,
                        Map<String, BigDecimal> breakdown, String note) {
        inv(amount.signum() > 0, "PositiveEstimate", "Estimate must be greater than 0");
        inv(insurerShare.add(patientShare).compareTo(amount) == 0, "SharesAddUp",
                "Insurer and patient shares must add up to the estimate");
        this.version = version;
        this.amount = amount;
        this.insurerShare = insurerShare;
        this.patientShare = patientShare;
        this.breakdown = Map.copyOf(breakdown);
        this.note = note;
    }

    public int getVersion() { return version; }
    public BigDecimal getAmount() { return amount; }
    public BigDecimal getInsurerShare() { return insurerShare; }
    public BigDecimal getPatientShare() { return patientShare; }
    public Map<String, BigDecimal> getBreakdown() { return breakdown; }
    public String getNote() { return note; }
    public EstimateStatus getStatus() { return status; }

    public void accept() {
        pre(status == EstimateStatus.PROPOSED, "EstimateStillOpen", "Only a proposed estimate can be accepted");
        status = EstimateStatus.ACCEPTED;
        post(status == EstimateStatus.ACCEPTED, "Accepted", "Estimate was not accepted");
    }

    public void reject() {
        pre(status == EstimateStatus.PROPOSED, "EstimateStillOpen", "Only a proposed estimate can be rejected");
        status = EstimateStatus.REJECTED;
        post(status == EstimateStatus.REJECTED, "Rejected", "Estimate was not rejected");
    }
}
