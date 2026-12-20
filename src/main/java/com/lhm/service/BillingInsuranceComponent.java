package com.lhm.service;

import static com.lhm.ocl.Ocl.pre;

import com.lhm.item.TreatmentItem;
import com.lhm.model.CostEstimate;
import com.lhm.model.InsurancePolicy;
import com.lhm.model.TreatmentCourse;
import com.lhm.util.Money;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

public class BillingInsuranceComponent implements IBillingService {

    private final IInsuranceGateway gateway;
    private final AuditTrail audit;

    public BillingInsuranceComponent(IInsuranceGateway gateway, AuditTrail audit) {
        this.gateway = gateway;
        this.audit = audit;
    }

    @Override
    public CostEstimate estimateCost(TreatmentCourse course, String policyNumber, LocalDate on) {
        pre(!course.getItems().isEmpty(), "CourseHasItems", "Cannot estimate an empty course");
        LocalDate date = on != null ? on : course.getStartDate();

        Map<String, BigDecimal> breakdown = new LinkedHashMap<>();
        for (TreatmentItem item : course.getItems()) {
            breakdown.merge(item.getCategory().name(), item.getCost(), BigDecimal::add);
        }
        if (course.getRestartFee().signum() > 0) {
            breakdown.put("RESTART_FEE", course.getRestartFee());
        }
        BigDecimal total = Money.round(breakdown.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add));
        BigDecimal insurerShare = Money.ZERO;
        String note = "SELF_PAY";

        if (policyNumber != null) {
            InsurancePolicy policy = course.getPatient().getPolicies().stream()
                    .filter(p -> p.getNumber().equals(policyNumber)).findFirst().orElse(null);
            pre(policy != null, "PatientOwnsPolicy", "Patient does not own policy " + policyNumber);
            if (gateway.verifyPolicy(policy, date)) {
                BigDecimal surcharge = BigDecimal.ZERO;
                for (Map.Entry<String, BigDecimal> rate : policy.getSurcharges().entrySet()) {
                    surcharge = surcharge.add(breakdown.getOrDefault(rate.getKey(), BigDecimal.ZERO)
                            .multiply(rate.getValue()));
                }
                surcharge = Money.round(surcharge);
                if (surcharge.signum() > 0) {
                    breakdown.put("INSURER_SURCHARGE", surcharge);
                    total = Money.round(total.add(surcharge));
                }
                BigDecimal eligible = total.subtract(policy.getExcess()).max(BigDecimal.ZERO);
                insurerShare = Money.round(eligible.multiply(policy.getCoverageRatio()));
                note = "INSURED";
            } else {
                note = "INSURANCE_UNVERIFIED_SELF_PAY";
                audit.record("INSURANCE_UNVERIFIED", course.getCourseId(), policyNumber);
            }
        }

        CostEstimate estimate = new CostEstimate(course.getEstimates().size() + 1, total, insurerShare,
                Money.round(total.subtract(insurerShare)), breakdown, note);
        course.recordEstimate(estimate);
        audit.record("ESTIMATE_PROPOSED", course.getCourseId(),
                "v" + estimate.getVersion() + " GBP " + Money.format(total) + " " + note);
        return estimate;
    }
}
