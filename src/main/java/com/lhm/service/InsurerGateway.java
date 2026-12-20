package com.lhm.service;

import com.lhm.model.InsurancePolicy;
import java.time.LocalDate;

/** Simulated insurer: confirms a policy when it is online and in date. */
public class InsurerGateway implements IInsuranceGateway {

    private boolean online;

    public InsurerGateway(boolean online) { this.online = online; }

    public void setOnline(boolean online) { this.online = online; }

    @Override
    public boolean verifyPolicy(InsurancePolicy policy, LocalDate on) {
        return online && policy.isInDate(on);
    }
}
