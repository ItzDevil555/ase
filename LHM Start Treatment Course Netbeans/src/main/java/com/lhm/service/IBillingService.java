package com.lhm.service;

import com.lhm.model.CostEstimate;
import com.lhm.model.TreatmentCourse;
import java.time.LocalDate;

public interface IBillingService {
    CostEstimate estimateCost(TreatmentCourse course, String policyNumber, LocalDate on);
}
