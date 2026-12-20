package com.lhm.model;

import static com.lhm.ocl.Ocl.inv;

import java.math.BigDecimal;

public class Surgeon extends Practitioner {

    private final BigDecimal theatreFee;

    public Surgeon(String staffId, String name, String speciality, BigDecimal theatreFee, int maxActiveCourses) {
        super(staffId, name, speciality, maxActiveCourses);
        inv(theatreFee.signum() >= 0, "NonNegativeFee", "Surgeon fee cannot be negative");
        this.theatreFee = theatreFee;
    }

    public BigDecimal getTheatreFee() { return theatreFee; }

    @Override
    public String getRole() { return "Surgeon"; }
}
