package com.lhm.service;

import static com.lhm.ocl.Ocl.pre;

import com.lhm.item.MedicineItem;
import com.lhm.item.TreatmentItem;
import com.lhm.model.Appointment;
import com.lhm.model.AppointmentMode;
import com.lhm.model.ChannelType;
import com.lhm.model.CostEstimate;
import com.lhm.model.HistoryEntry;
import com.lhm.model.Patient;
import com.lhm.model.Practitioner;
import com.lhm.model.TreatmentCourse;
import com.lhm.notification.AppointmentNotification;
import com.lhm.notification.PrescriptionNotification;
import com.lhm.notification.TreatmentNotification;
import com.lhm.util.Money;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Facade: the only class the screens talk to. */
public class LHMSystem {

    private final AuditTrail audit = new AuditTrail();
    private final PatientManagementComponent patients = new PatientManagementComponent(audit);
    private final TreatmentManagementComponent treatments = new TreatmentManagementComponent(audit);
    private final InsurerGateway insurer;
    private final BillingInsuranceComponent billing;
    private final NotificationServiceComponent notifications = new NotificationServiceComponent(audit);

    public LHMSystem(boolean insurerOnline) {
        insurer = new InsurerGateway(insurerOnline);
        billing = new BillingInsuranceComponent(insurer, audit);
    }

    public AuditTrail getAudit() { return audit; }
    public PatientManagementComponent patients() { return patients; }
    public TreatmentManagementComponent treatments() { return treatments; }
    public InsurerGateway insurer() { return insurer; }
    public NotificationServiceComponent notifications() { return notifications; }

    // ---- use case steps (names follow the Assignment 1 sequence diagram) ----
    public Patient registerPatient(String id, String name, String email, String phone, ChannelType channel,
                                   String... allergies) {
        return patients.registerPatient(id, name, email, phone, channel, allergies);
    }

    public Appointment bookAppointment(String patientId, LocalDate when, AppointmentMode mode) {
        Appointment appointment = patients.bookAppointment(patientId, when, mode);
        notifications.notify(appointment.getPatient(), ch -> new AppointmentNotification(ch, when, mode));
        return appointment;
    }

    public Practitioner allocatePractitioner(String courseId) {
        return treatments.allocatePractitioner(treatments.getCourse(courseId));
    }

    public void addItem(String courseId, TreatmentItem item) {
        TreatmentCourse course = treatments.getCourse(courseId);
        course.addItem(item);
        if (course.isEstimateStale()) {
            audit.record("REESTIMATE_REQUIRED", courseId, item.getDescription());
        }
        if (item instanceof MedicineItem medicine && medicine.isRepeatable()) {
            notifications.notify(course.getPatient(),
                    ch -> new PrescriptionNotification(ch, medicine.getDescription(), true));
        }
    }

    public CostEstimate estimateCost(String courseId, String policyNumber) {
        return billing.estimateCost(treatments.getCourse(courseId), policyNumber, null);
    }

    public CostEstimate respondToEstimate(String courseId, boolean accepted) {
        List<CostEstimate> all = treatments.getCourse(courseId).getEstimates();
        CostEstimate estimate = all.get(all.size() - 1);
        if (accepted) {
            estimate.accept();
        } else {
            estimate.reject();
        }
        audit.record("ESTIMATE_" + estimate.getStatus(), courseId, "v" + estimate.getVersion());
        return estimate;
    }

    public TreatmentCourse activateCourse(String courseId) {
        TreatmentCourse course = treatments.getCourse(courseId);
        course.activate();
        for (TreatmentItem item : course.getItems()) {
            course.getPatient().getRecord().addEntry(course.getStartDate(), item.getCategory().name(),
                    item.getDescription());
        }
        audit.record("COURSE_ACTIVATED", courseId, course.getPractitioner().getName());
        notifications.notify(course.getPatient(), ch -> new TreatmentNotification(ch, courseId,
                "your course has started with " + course.getPractitioner().getName() + "."));
        return course;
    }

    public void suspendCourse(String courseId) {
        treatments.getCourse(courseId).suspend();
        audit.record("COURSE_SUSPENDED", courseId, "");
    }

    public void restartCourse(String courseId, BigDecimal fee) {
        treatments.getCourse(courseId).restart(fee);
        audit.record("COURSE_RESTARTED", courseId, "fee GBP " + Money.format(fee));
    }

    public void cancelCourse(String courseId) {
        treatments.getCourse(courseId).cancel();
        audit.record("COURSE_CANCELLED", courseId, "");
    }

    public void completeCourse(String courseId, BigDecimal finalCost, LocalDate when) {
        TreatmentCourse course = treatments.getCourse(courseId);
        course.complete(finalCost, when);
        audit.record("COURSE_COMPLETED", courseId, "GBP " + Money.format(finalCost) + " on " + when);
        notifications.notify(course.getPatient(),
                ch -> new TreatmentNotification(ch, courseId, "your course is complete."));
    }

    /** Site manager request: every course, any status. */
    public List<TreatmentCourse> listAllCourses() { return treatments.listAllCourses(); }

    public String printHistory(String patientId, LocalDate start, LocalDate end) {
        Patient patient = patients.findPatient(patientId);
        pre(patient != null, "PatientExists", "Unknown patient " + patientId);
        var allergies = patient.getRecord().getAllergies();
        StringBuilder text = new StringBuilder("History for " + patient.getName() + " (allergies: "
                + (allergies.isEmpty() ? "none" : String.join(", ", allergies)) + ")");
        for (Map.Entry<String, List<HistoryEntry>> group : patient.getRecord().history(start, end).entrySet()) {
            text.append("\n  ").append(group.getKey());
            for (HistoryEntry entry : group.getValue()) {
                text.append("\n    ").append(entry.date()).append("  ").append(entry.description());
            }
        }
        return text.toString();
    }

    /** The whole use case in one call: main flow plus the alternative flows. */
    public TreatmentCourse startTreatmentCourse(String patientId, String courseId, LocalDate when,
                                                AppointmentMode mode, List<TreatmentItem> items,
                                                NewPatient newPatient, String policyNumber, boolean accept) {
        if (patients.findPatient(patientId) == null) {                       // alt: client not found
            pre(newPatient != null, "PatientDetailsSupplied", "Unknown patient and no details to register");
            registerPatient(patientId, newPatient.name(), newPatient.email(), newPatient.phone(),
                    newPatient.channel(), newPatient.allergies());
        }
        Appointment appointment = bookAppointment(patientId, when, mode);
        treatments.createCourse(courseId, patients.findPatient(patientId), appointment.getWhen());
        allocatePractitioner(courseId);
        for (TreatmentItem item : items) {
            addItem(courseId, item);
        }
        estimateCost(courseId, policyNumber);
        respondToEstimate(courseId, accept);
        return accept ? activateCourse(courseId) : treatments.getCourse(courseId);
    }
}
