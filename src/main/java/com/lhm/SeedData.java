package com.lhm;

import com.lhm.model.ChannelType;
import com.lhm.model.Consultant;
import com.lhm.model.InsurancePolicy;
import com.lhm.model.Patient;
import com.lhm.model.Surgeon;
import com.lhm.service.LHMSystem;
import com.lhm.util.Money;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

/** Test data used by the demo and by the unit tests. */
public final class SeedData {

    private SeedData() {
    }

    public static LHMSystem create() {
        LHMSystem system = new LHMSystem(true);
        system.treatments().registerPractitioner(new Surgeon("PR-01", "Dr Elena Rossi", "Orthopaedics", Money.of("500"), 2));
        system.treatments().registerPractitioner(new Consultant("PR-02", "Dr James Okafor", "General Medicine", 2));
        system.treatments().registerPractitioner(new Consultant("PR-03", "Dr Mei Lin", "Cardiology", 1));

        Patient hannah = system.registerPatient("P-001", "Hannah Clarke", "hannah.clarke@example.co.uk",
                "07700 900101", ChannelType.EMAIL, "penicillin");
        hannah.addPolicy(new InsurancePolicy("BUPA-77120", "BUPA", new BigDecimal("0.80"), Money.of("100"),
                LocalDate.of(2027, 6, 30),
                Map.of("MEDICINE", new BigDecimal("0.10"), "EXTERNAL", new BigDecimal("0.05"))));
        hannah.getRecord().addEntry(LocalDate.of(2024, 3, 12), "CONSULTATION", "Knee pain assessment");
        hannah.getRecord().addEntry(LocalDate.of(2025, 9, 2), "MEDICINE", "Naproxen course");

        Patient priya = system.registerPatient("P-003", "Priya Nair", "priya.nair@example.co.uk",
                "07700 900103", ChannelType.PORTAL);
        priya.addPolicy(new InsurancePolicy("AXA-4431", "AXA", new BigDecimal("0.90"), Money.of("50"),
                LocalDate.of(2026, 9, 30), Map.of()));                       // expired
        return system;
    }
}
