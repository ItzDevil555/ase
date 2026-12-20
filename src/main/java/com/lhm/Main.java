package com.lhm;

import com.lhm.item.ConsultationItem;
import com.lhm.item.ExternalServiceItem;
import com.lhm.item.MedicineItem;
import com.lhm.item.ProcedureItem;
import com.lhm.model.AppointmentMode;
import com.lhm.model.Appointment;
import com.lhm.model.ChannelType;
import com.lhm.model.CostEstimate;
import com.lhm.model.Patient;
import com.lhm.model.Surgeon;
import com.lhm.model.TreatmentCourse;
import com.lhm.ocl.Ocl;
import com.lhm.service.LHMSystem;
import com.lhm.util.Money;
import java.time.LocalDate;
import java.util.List;

/** Demo of the Start Treatment Course use case: three scenarios, then history and audit trail. */
public class Main {

    public static void main(String[] args) {
        LHMSystem system = SeedData.create();
        Surgeon rossi = (Surgeon) system.treatments().getPractitioners().get(0);

        System.out.println("=== Scenario A: insured patient, main flow (TC-001) ===");
        System.out.println("Allergy guard, adding amoxicillin to a penicillin-allergic record:");
        try {
            Patient hannah = system.patients().findPatient("P-001");
            new TreatmentCourse("TC-PROBE", hannah, LocalDate.of(2026, 12, 21))
                    .addItem(new MedicineItem("X", "Amoxicillin", Money.of("8"), "penicillin", 1, false));
        } catch (Ocl.Violation violation) {
            System.out.println("blocked -> " + violation.getMessage());
        }
        TreatmentCourse tc1 = system.startTreatmentCourse("P-001", "TC-001", LocalDate.of(2026, 12, 21),
                AppointmentMode.ONLINE, List.of(
                        new ConsultationItem("IT-01", "Orthopaedic consultation", Money.of("150"), 45),
                        new ProcedureItem("IT-02", "Knee arthroscopy", Money.of("1800"), 3, List.of(rossi)),
                        new MedicineItem("IT-03", "Ibuprofen 400mg", Money.of("12.50"), "ibuprofen", 2, false),
                        new ExternalServiceItem("IT-04", "MRI at St Mary's Imaging", Money.of("400"),
                                "St Mary's Imaging", Money.of("60"))),
                null, "BUPA-77120", true);
        CostEstimate est = tc1.acceptedEstimate().orElseThrow();
        System.out.printf("TC-001 %s: total GBP %s, insurer GBP %s, patient GBP %s, practitioner %s%n",
                tc1.getStatus(), Money.format(est.getAmount()), Money.format(est.getInsurerShare()),
                Money.format(est.getPatientShare()), tc1.getPractitioner().getName());

        System.out.println("\n=== Scenario B: walk-in, new patient, estimate rejected then revised (TC-002) ===");
        system.notifications().getChannel(ChannelType.SMS).setOnline(false);
        system.registerPatient("P-002", "Omar Rahman", "omar.rahman@example.co.uk", "07700 900102", ChannelType.SMS);
        Appointment appointment = system.bookAppointment("P-002", LocalDate.of(2026, 12, 22), AppointmentMode.WALK_IN);
        system.treatments().createCourse("TC-002", system.patients().findPatient("P-002"), appointment.getWhen());
        system.allocatePractitioner("TC-002");
        ConsultationItem consult = new ConsultationItem("IT-05", "Respiratory consultation", Money.of("120"), 60);
        system.addItem("TC-002", consult);
        system.addItem("TC-002", new ProcedureItem("IT-06", "Flu vaccination", Money.of("80"), 1, List.of()));
        system.addItem("TC-002", new MedicineItem("IT-07", "Salbutamol inhaler", Money.of("9"), "salbutamol", 3, true));
        CostEstimate v1 = system.estimateCost("TC-002", null);
        system.respondToEstimate("TC-002", false);
        consult.setMinutes(30);
        CostEstimate v2 = system.estimateCost("TC-002", null);
        system.respondToEstimate("TC-002", true);
        system.activateCourse("TC-002");
        System.out.printf("v%d GBP %s %s -> v%d GBP %s %s%n", v1.getVersion(), Money.format(v1.getAmount()),
                v1.getStatus(), v2.getVersion(), Money.format(v2.getAmount()), v2.getStatus());

        System.out.println("\n=== Scenario C: expired policy falls back to self-pay, suspend and restart (TC-003) ===");
        system.treatments().createCourse("TC-003", system.patients().findPatient("P-003"), LocalDate.of(2026, 12, 23));
        system.allocatePractitioner("TC-003");
        system.addItem("TC-003", new ConsultationItem("IT-08", "Cardiology review", Money.of("200"), 30));
        CostEstimate est3 = system.estimateCost("TC-003", "AXA-4431");
        system.respondToEstimate("TC-003", true);
        system.activateCourse("TC-003");
        system.suspendCourse("TC-003");
        system.restartCourse("TC-003", Money.of("40"));
        CostEstimate est4 = system.estimateCost("TC-003", "AXA-4431");
        System.out.printf("first estimate GBP %s (%s); after restart GBP %s%n", Money.format(est3.getAmount()),
                est3.getNote(), Money.format(est4.getAmount()));
        system.completeCourse("TC-003", est4.getAmount(), LocalDate.of(2027, 1, 10));

        System.out.println("\n=== Site manager list and patient history ===");
        for (TreatmentCourse c : system.listAllCourses()) {
            System.out.printf("%s  %-14s %-10s items=%d%n", c.getCourseId(), c.getPatient().getName(),
                    c.getStatus(), c.getItems().size());
        }
        System.out.println(system.printHistory("P-001", LocalDate.of(2024, 1, 1), LocalDate.of(2026, 12, 31)));

        System.out.println("\n=== Audit trail ===");
        system.getAudit().getEntries().forEach(System.out::println);
    }
}
