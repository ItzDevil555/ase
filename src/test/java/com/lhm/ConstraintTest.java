package com.lhm;

import static org.junit.jupiter.api.Assertions.*;

import com.lhm.item.*;
import com.lhm.model.*;
import com.lhm.ocl.Ocl;
import com.lhm.service.*;
import com.lhm.util.Money;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** One test for each rule in Table 2 that the other classes do not reach (R1, R2, R3, R7 to R13 and the extra guards). */
class ConstraintTest {

    private LHMSystem system;

    @BeforeEach
    void setUp() {
        system = SeedData.create();
    }

    private static String ruleOf(Class<? extends Ocl.Violation> type, org.junit.jupiter.api.function.Executable action) {
        return assertThrows(type, action).getRule();
    }

    private TreatmentCourse plannedCourseWithItem(String id) {
        system.treatments().createCourse(id, system.patients().findPatient("P-003"), LocalDate.of(2026, 12, 23));
        system.allocatePractitioner(id);
        system.addItem(id, new ConsultationItem("1", "c", Money.of("100"), 30));
        return system.treatments().getCourse(id);
    }

    private TreatmentCourse activeCourse(String id) {
        TreatmentCourse c = plannedCourseWithItem(id);
        system.estimateCost(id, null);
        system.respondToEstimate(id, true);
        system.activateCourse(id);
        return c;
    }

    // ---- R1, R2 Patient ----
    @Test
    void patientNeedsNameAndEmail() {
        assertEquals("ValidPatientContact", ruleOf(Ocl.InvariantViolation.class,
                () -> new Patient("P", " ", "a@b.com", "0", ChannelType.EMAIL)));
        assertEquals("ValidPatientContact", ruleOf(Ocl.InvariantViolation.class,
                () -> new Patient("P", "Name", "no-at-sign", "0", ChannelType.EMAIL)));
    }

    @Test
    void everyPatientOwnsExactlyOneMedicalRecord() {
        Patient p = new Patient("P", "Name", "a@b.com", "0", ChannelType.EMAIL, "Latex");
        assertNotNull(p.getRecord());
        assertSame(p.getRecord(), p.getRecord());
        assertTrue(p.getRecord().hasAllergy("latex")); // allergy lookup ignores case
    }

    // ---- R3 course invariants ----
    @Test
    void itemWithZeroCostBreaksPositiveItemCost() {
        TreatmentItem free = new TreatmentItem("Z", "free", Money.of("1")) {
            @Override public ItemCategory getCategory() { return ItemCategory.CONSULTATION; }
            @Override public BigDecimal getCost() { return Money.ZERO; }
            @Override public int getDurationMinutes() { return 5; }
        };
        TreatmentCourse c = new TreatmentCourse("C", system.patients().findPatient("P-001"), LocalDate.of(2026, 12, 21));
        assertEquals("PositiveItemCost", ruleOf(Ocl.InvariantViolation.class, () -> c.addItem(free)));
    }

    @Test
    void plannedCourseMayBeEmptyButCannotBeEstimated() {
        system.treatments().createCourse("E", system.patients().findPatient("P-001"), LocalDate.of(2026, 12, 21));
        assertDoesNotThrow(() -> system.treatments().getCourse("E").checkInvariants());
        assertEquals("CourseHasItems", ruleOf(Ocl.PreconditionViolation.class, () -> system.estimateCost("E", null)));
    }

    // ---- R4 item attributes ----
    @Test
    void itemAttributeInvariants() {
        assertEquals("PositiveDuration", ruleOf(Ocl.InvariantViolation.class,
                () -> new ConsultationItem("I", "c", Money.of("10"), 0)));
        assertEquals("ValidPackCount", ruleOf(Ocl.InvariantViolation.class,
                () -> new MedicineItem("I", "m", Money.of("10"), "x", 0, false)));
        assertEquals("NonNegativeProviderCharge", ruleOf(Ocl.InvariantViolation.class,
                () -> new ExternalServiceItem("I", "e", Money.of("10"), "P", Money.of("-1"))));
        assertEquals("PositiveDuration", ruleOf(Ocl.PreconditionViolation.class,
                () -> new ConsultationItem("I", "c", Money.of("10"), 30).setMinutes(-5)));
    }

    // ---- R5 ----
    @Test
    void addItemPostConditionFlagsStaleEstimateOnActiveCourse() {
        TreatmentCourse c = activeCourse("A1");
        assertFalse(c.isEstimateStale());
        system.addItem("A1", new ConsultationItem("2", "follow-up", Money.of("90"), 30));
        assertTrue(c.isEstimateStale());
        assertTrue(system.getAudit().getEntries().stream().anyMatch(e -> e.contains("REESTIMATE_REQUIRED")));
    }

    // ---- R6 ----
    @Test
    void allocationFailsWhenEveryPractitionerIsFull() {
        for (int i = 1; i <= 5; i++) { // seed capacity is 2 + 2 + 1
            system.treatments().createCourse("T" + i, system.patients().findPatient("P-001"), LocalDate.of(2026, 12, 21));
        }
        for (int i = 1; i <= 5; i++) {
            system.allocatePractitioner("T" + i);
        }
        system.treatments().createCourse("T6", system.patients().findPatient("P-001"), LocalDate.of(2026, 12, 21));
        assertEquals("PractitionerAvailable", ruleOf(Ocl.PreconditionViolation.class, () -> system.allocatePractitioner("T6")));
    }

    @Test
    void fullPractitionerCannotBeAssignedDirectly() {
        Consultant full = new Consultant("F", "Dr F", "GP", 1);
        full.assign("X");
        assertEquals("PractitionerAvailable", ruleOf(Ocl.PreconditionViolation.class, () -> full.assign("Y")));
        assertEquals("ValidCaseload", ruleOf(Ocl.InvariantViolation.class, () -> new Consultant("G", "Dr G", "GP", 0)));
    }

    // ---- R7 ----
    @Test
    void estimateNeedsAPolicyThePatientOwns() {
        plannedCourseWithItem("P1");
        assertEquals("PatientOwnsPolicy", ruleOf(Ocl.PreconditionViolation.class,
                () -> system.estimateCost("P1", "BUPA-77120"))); // belongs to P-001, not P-003
    }

    @Test
    void recordEstimateRejectsOutOfSequenceVersion() {
        TreatmentCourse c = plannedCourseWithItem("V1");
        CostEstimate wrongVersion = new CostEstimate(5, Money.of("100"), Money.ZERO, Money.of("100"), Map.of(), "x");
        assertEquals("EstimateVersioned", ruleOf(Ocl.PostconditionViolation.class, () -> c.recordEstimate(wrongVersion)));
    }

    // ---- R8, R9 ----
    @Test
    void estimateInvariants() {
        assertEquals("PositiveEstimate", ruleOf(Ocl.InvariantViolation.class,
                () -> new CostEstimate(1, Money.ZERO, Money.ZERO, Money.ZERO, Map.of(), "x")));
        assertEquals("SharesAddUp", ruleOf(Ocl.InvariantViolation.class,
                () -> new CostEstimate(1, Money.of("100"), Money.of("60"), Money.of("30"), Map.of(), "x")));
    }

    @Test
    void estimateCanOnlyBeAnsweredOnce() {
        plannedCourseWithItem("R1");
        system.estimateCost("R1", null);
        system.respondToEstimate("R1", true);
        assertEquals("EstimateStillOpen", ruleOf(Ocl.PreconditionViolation.class, () -> system.respondToEstimate("R1", false)));
        assertEquals(EstimateStatus.ACCEPTED, system.treatments().getCourse("R1").getEstimates().get(0).getStatus());
    }

    // ---- R10 to R12 course life cycle ----
    @Test
    void activeCourseCannotBeActivatedAgain() {
        activeCourse("L1");
        assertEquals("ActivatePlannedOnly", ruleOf(Ocl.PreconditionViolation.class, () -> system.activateCourse("L1")));
    }

    @Test
    void onlyActiveCoursesCanBeSuspended() {
        plannedCourseWithItem("L2");
        assertEquals("SuspendActiveOnly", ruleOf(Ocl.PreconditionViolation.class, () -> system.suspendCourse("L2")));
    }

    @Test
    void closedCourseCannotBeCancelledAgain() {
        plannedCourseWithItem("L3");
        system.cancelCourse("L3");
        assertEquals("CancelOpenOnly", ruleOf(Ocl.PreconditionViolation.class, () -> system.cancelCourse("L3")));
    }

    @Test
    void cancelledCourseCanRestartAndTakesItsPractitionerBack() {
        TreatmentCourse c = activeCourse("L4");
        Practitioner p = c.getPractitioner();
        system.cancelCourse("L4");
        assertFalse(p.getActiveCourses().contains("L4"));
        system.restartCourse("L4", Money.of("25"));
        assertEquals(CourseStatus.ACTIVE, c.getStatus());
        assertTrue(p.getActiveCourses().contains("L4"));
    }

    @Test
    void restartNeedsSuspendedOrCancelledStateAndPositiveFee() {
        activeCourse("L5");
        assertEquals("ValidRestartState", ruleOf(Ocl.PreconditionViolation.class,
                () -> system.restartCourse("L5", Money.of("40"))));
        system.suspendCourse("L5");
        assertEquals("ValidRestartState", ruleOf(Ocl.PreconditionViolation.class,
                () -> system.restartCourse("L5", Money.ZERO)));
    }

    @Test
    void onlyActiveCoursesCanComplete() {
        plannedCourseWithItem("L6");
        assertEquals("CompleteActiveOnly", ruleOf(Ocl.PreconditionViolation.class,
                () -> system.completeCourse("L6", Money.of("10"), LocalDate.of(2027, 1, 1))));
    }

    @Test
    void completionNeedsANonNegativeFinalCost() {
        activeCourse("L7");
        assertEquals("ValidCompletion", ruleOf(Ocl.PreconditionViolation.class,
                () -> system.completeCourse("L7", Money.of("-1"), LocalDate.of(2027, 1, 1))));
    }

    @Test
    void courseCannotCompleteWhileItsEstimateIsStale() {
        activeCourse("L8");
        system.addItem("L8", new ConsultationItem("2", "follow-up", Money.of("90"), 30));
        assertEquals("EstimateCurrent", ruleOf(Ocl.PreconditionViolation.class,
                () -> system.completeCourse("L8", Money.of("190"), LocalDate.of(2027, 1, 1))));
        system.estimateCost("L8", null); // a new version clears the flag
        assertDoesNotThrow(() -> system.completeCourse("L8", Money.of("190"), LocalDate.of(2027, 1, 1)));
    }

    // ---- R13 ----
    @Test
    void policyRatioAndExcessAreChecked() {
        assertEquals("ValidCoverageRatio", ruleOf(Ocl.InvariantViolation.class, () -> new InsurancePolicy("X", "I",
                BigDecimal.ZERO, Money.ZERO, LocalDate.of(2027, 1, 1), Map.of())));
        assertEquals("ValidCoverageRatio", ruleOf(Ocl.InvariantViolation.class, () -> new InsurancePolicy("X", "I",
                new BigDecimal("1.10"), Money.ZERO, LocalDate.of(2027, 1, 1), Map.of())));
        assertEquals("NonNegativeExcess", ruleOf(Ocl.InvariantViolation.class, () -> new InsurancePolicy("X", "I",
                BigDecimal.ONE, Money.of("-1"), LocalDate.of(2027, 1, 1), Map.of())));
        assertDoesNotThrow(() -> new InsurancePolicy("X", "I", BigDecimal.ONE, Money.ZERO, LocalDate.of(2027, 1, 1), Map.of()));
    }

    // ---- guards in the components and the facade ----
    @Test
    void unknownIdsAreRejected() {
        assertEquals("PatientExists", ruleOf(Ocl.PreconditionViolation.class,
                () -> system.bookAppointment("P-404", LocalDate.of(2026, 12, 21), AppointmentMode.WALK_IN)));
        assertEquals("CourseExists", ruleOf(Ocl.PreconditionViolation.class, () -> system.treatments().getCourse("NOPE")));
        assertEquals("PatientDetailsSupplied", ruleOf(Ocl.PreconditionViolation.class,
                () -> system.startTreatmentCourse("P-404", "C", LocalDate.of(2026, 12, 21), AppointmentMode.ONLINE,
                        List.of(), null, null, true)));
    }

    @Test
    void duplicateCourseIdIsRejected() {
        plannedCourseWithItem("D1");
        assertEquals("UniqueCourseId", ruleOf(Ocl.PreconditionViolation.class,
                () -> system.treatments().createCourse("D1", system.patients().findPatient("P-003"), LocalDate.of(2026, 12, 23))));
    }

    @Test
    void newPatientIsRegisteredByTheMainFlowWhenDetailsAreSupplied() {
        TreatmentCourse c = system.startTreatmentCourse("P-77", "N1", LocalDate.of(2026, 12, 24), AppointmentMode.WALK_IN,
                List.of(new ConsultationItem("1", "c", Money.of("100"), 30)),
                new NewPatient("New Person", "new@example.com", "07700 900077", ChannelType.EMAIL), null, true);
        assertEquals(CourseStatus.ACTIVE, c.getStatus());
        assertNotNull(system.patients().findPatient("P-77"));
    }

    @Test
    void notificationAlwaysHasAChannel() {
        assertEquals("OneChannel", ruleOf(Ocl.InvariantViolation.class,
                () -> new com.lhm.notification.TreatmentNotification(null, "C", "hi")));
        com.lhm.notification.Notification n = new com.lhm.notification.TreatmentNotification(
                new com.lhm.notification.EmailChannel(), "C", "hi");
        assertEquals("OneChannel", ruleOf(Ocl.InvariantViolation.class, () -> n.setChannel(null)));
    }

    @Test
    void oclHelpersThrowTheirOwnExceptionKind() {
        assertThrows(Ocl.InvariantViolation.class, () -> Ocl.inv(false, "R", "m"));
        assertThrows(Ocl.PreconditionViolation.class, () -> Ocl.pre(false, "R", "m"));
        assertThrows(Ocl.PostconditionViolation.class, () -> Ocl.post(false, "R", "m"));
        assertDoesNotThrow(() -> Ocl.pre(true, "R", "m"));
    }
}
