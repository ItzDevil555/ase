package com.lhm;

import static org.junit.jupiter.api.Assertions.*;

import com.lhm.item.*;
import com.lhm.model.*;
import com.lhm.notification.*;
import com.lhm.ocl.Ocl;
import com.lhm.service.*;
import com.lhm.util.Money;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class FlowTest {

    private LHMSystem system;

    @BeforeEach
    void setUp() {
        system = SeedData.create();
    }

    private TreatmentCourse start(String course, String patient, String policy, boolean accept) {
        Surgeon rossi = (Surgeon) system.treatments().getPractitioners().get(0);
        return system.startTreatmentCourse(patient, course, LocalDate.of(2026, 12, 21), AppointmentMode.ONLINE,
                List.of(new ConsultationItem("1", "c", Money.of("150"), 45),
                        new ProcedureItem("2", "p", Money.of("1800"), 3, List.of(rossi)),
                        new MedicineItem("3", "m", Money.of("12.50"), "ibuprofen", 2, false),
                        new ExternalServiceItem("4", "e", Money.of("400"), "X", Money.of("60"))),
                null, policy, accept);
    }

    @Test
    void insuredEstimateSplitsBetweenInsurerAndPatient() {
        TreatmentCourse c = start("TC-1", "P-001", "BUPA-77120", true);
        CostEstimate e = c.acceptedEstimate().orElseThrow();
        assertEquals(Money.of("3530.50"), e.getAmount());
        assertEquals(Money.of("2744.40"), e.getInsurerShare());
        assertEquals(Money.of("786.10"), e.getPatientShare());
        assertEquals(CourseStatus.ACTIVE, c.getStatus());
    }

    @Test
    void rejectedEstimateLeavesCoursePlanned() {
        TreatmentCourse c = start("TC-1", "P-001", "BUPA-77120", false);
        assertEquals(CourseStatus.PLANNED, c.getStatus());
        assertEquals(EstimateStatus.REJECTED, c.getEstimates().get(0).getStatus());
    }

    @Test
    void revisedEstimateGetsNextVersion() {
        system.registerPatient("P-9", "New Person", "n@example.com", "07700 900009", ChannelType.EMAIL);
        system.treatments().createCourse("TC-9", system.patients().findPatient("P-9"), LocalDate.of(2026, 12, 22));
        ConsultationItem consult = new ConsultationItem("1", "c", Money.of("120"), 60);
        system.addItem("TC-9", consult);
        CostEstimate v1 = system.estimateCost("TC-9", null);
        system.respondToEstimate("TC-9", false);
        consult.setMinutes(30);
        CostEstimate v2 = system.estimateCost("TC-9", null);
        assertEquals(2, v2.getVersion());
        assertTrue(v2.getAmount().compareTo(v1.getAmount()) < 0);
    }

    @Test
    void expiredPolicyFallsBackToSelfPay() {
        system.treatments().createCourse("TC-3", system.patients().findPatient("P-003"), LocalDate.of(2026, 12, 23));
        system.addItem("TC-3", new ConsultationItem("1", "c", Money.of("200"), 30));
        CostEstimate e = system.estimateCost("TC-3", "AXA-4431");
        assertEquals("INSURANCE_UNVERIFIED_SELF_PAY", e.getNote());
        assertEquals(Money.ZERO, e.getInsurerShare());
    }

    @Test
    void suspendRestartAddsFeeToNextEstimate() {
        system.treatments().createCourse("TC-3", system.patients().findPatient("P-003"), LocalDate.of(2026, 12, 23));
        system.allocatePractitioner("TC-3");
        system.addItem("TC-3", new ConsultationItem("1", "c", Money.of("200"), 30));
        system.estimateCost("TC-3", null);
        system.respondToEstimate("TC-3", true);
        system.activateCourse("TC-3");
        system.suspendCourse("TC-3");
        system.restartCourse("TC-3", Money.of("40"));
        assertEquals(Money.of("240.00"), system.estimateCost("TC-3", null).getAmount());
    }

    @Test
    void completionReleasesPractitioner() {
        TreatmentCourse c = start("TC-1", "P-001", null, true);
        Practitioner p = c.getPractitioner();
        assertTrue(p.getActiveCourses().contains("TC-1"));
        system.completeCourse("TC-1", Money.of("100"), LocalDate.of(2027, 1, 5));
        assertFalse(p.getActiveCourses().contains("TC-1"));
    }

    @Test
    void completionBeforeStartDateIsRejected() {
        start("TC-1", "P-001", null, true);
        assertThrows(Ocl.PreconditionViolation.class,
                () -> system.completeCourse("TC-1", Money.of("100"), LocalDate.of(2026, 1, 1)));
    }

    @Test
    void caseloadLimitMovesAllocationToNextPractitioner() {
        for (int i = 1; i <= 3; i++) {
            system.treatments().createCourse("T" + i, system.patients().findPatient("P-001"), LocalDate.of(2026, 12, 21));
            system.allocatePractitioner("T" + i);
        }
        assertEquals("Dr Elena Rossi", system.treatments().getCourse("T1").getPractitioner().getName());
        assertEquals("Dr James Okafor", system.treatments().getCourse("T3").getPractitioner().getName());
    }

    @Test
    void historyIsGroupedByCategoryInsideDateWindow() {
        var history = system.patients().findPatient("P-001").getRecord()
                .history(LocalDate.of(2025, 1, 1), LocalDate.of(2026, 1, 1));
        assertEquals(1, history.size());
        assertTrue(history.containsKey("MEDICINE"));
    }

    @Test
    void duplicatePatientIdIsRejected() {
        assertThrows(Ocl.PreconditionViolation.class,
                () -> system.registerPatient("P-001", "Dup", "d@example.com", "07700 900008", ChannelType.EMAIL));
    }
}
