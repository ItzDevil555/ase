package com.lhm.service;

import com.lhm.model.InsurancePolicy;
import java.time.LocalDate;

public interface IInsuranceGateway {
    boolean verifyPolicy(InsurancePolicy policy, LocalDate on);
}
