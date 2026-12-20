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

class OclRuleTest {

    private Patient patient() {
        return new Patient("P", "Test Patient", "t@example.com", "07700 900000", ChannelType.EMAIL, "penicillin");
    }

    private TreatmentCourse course() {
        return new TreatmentCourse("C", patient(), LocalDate.of(2026, 12, 21));
    }

    @Test
    void allergyConflictIsBlocked() {
        var ex = assertThrows(Ocl.PreconditionViolation.class,
                () -> course().addItem(new MedicineItem("I", "Amoxicillin", Money.of("8"), "penicillin", 1, false)));
        assertEquals("NoAllergyConflict", ex.getRule());
    }

    @Test
    void cancelledCourseCannotBeEdited() {
        TreatmentCourse c = course();
        c.addItem(new ConsultationItem("I", "c", Money.of("100"), 30));
        c.cancel();
        var ex = assertThrows(Ocl.PreconditionViolation.class,
                () -> c.addItem(new ConsultationItem("J", "d", Money.of("100"), 30)));
        assertEquals("CourseEditable", ex.getRule());
    }

    @Test
    void zeroBaseFeeBreaksInvariant() {
        assertThrows(Ocl.InvariantViolation.class, () -> new ConsultationItem("I", "c", BigDecimal.ZERO, 30));
    }

    @Test
    void complexityOutsideRangeIsRejected() {
        assertThrows(Ocl.Violation.class, () -> new ProcedureItem("I", "p", Money.of("100"), 6, List.of()));
    }

    @Test
    void expiredPolicyReportsNotInDate() {
        InsurancePolicy p = new InsurancePolicy("X", "AXA", new BigDecimal("0.9"), Money.of("50"),
                LocalDate.of(2026, 9, 30), java.util.Map.of());
        assertFalse(p.isInDate(LocalDate.of(2026, 12, 1)));
    }

    @Test
    void courseCannotActivateWithoutPractitioner() {
        TreatmentCourse c = course();
        c.addItem(new ConsultationItem("I", "c", Money.of("100"), 30));
        var ex = assertThrows(Ocl.PreconditionViolation.class, c::activate);
        assertEquals("PractitionerAllocated", ex.getRule());
    }

    @Test
    void courseCannotActivateWithoutAcceptedEstimate() {
        TreatmentCourse c = course();
        c.addItem(new ConsultationItem("I", "c", Money.of("100"), 30));
        c.allocatePractitioner(new Consultant("A", "Dr A", "GP", 2));
        var ex = assertThrows(Ocl.PreconditionViolation.class, c::activate);
        assertEquals("EstimateAccepted", ex.getRule());
    }

    @Test
    void secondPractitionerIsRejected() {
        TreatmentCourse c = course();
        c.allocatePractitioner(new Consultant("A", "Dr A", "GP", 2));
        var ex = assertThrows(Ocl.PreconditionViolation.class,
                () -> c.allocatePractitioner(new Consultant("B", "Dr B", "GP", 2)));
        assertEquals("OneContactPractitioner", ex.getRule());
    }
}
