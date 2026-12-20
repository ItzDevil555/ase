package com.lhm.service;

import static com.lhm.ocl.Ocl.pre;

import com.lhm.model.Appointment;
import com.lhm.model.AppointmentMode;
import com.lhm.model.ChannelType;
import com.lhm.model.Patient;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class PatientManagementComponent implements IPatientAdmin {

    private final Map<String, Patient> patients = new LinkedHashMap<>();
    private final AuditTrail audit;
    private int appointmentCount;

    public PatientManagementComponent(AuditTrail audit) { this.audit = audit; }

    @Override
    public Patient registerPatient(String id, String name, String email, String phone, ChannelType channel,
                                   String... allergies) {
        pre(!patients.containsKey(id), "UniquePatientId", id + " already registered");
        Patient patient = new Patient(id, name, email, phone, channel, allergies);
        patients.put(id, patient);
        audit.record("PATIENT_REGISTERED", id, name);
        return patient;
    }

    @Override
    public Patient findPatient(String id) { return patients.get(id); }

    public List<Patient> listPatients() { return List.copyOf(patients.values()); }

    @Override
    public Appointment bookAppointment(String patientId, LocalDate when, AppointmentMode mode) {
        Patient patient = findPatient(patientId);
        pre(patient != null, "PatientExists", "Unknown patient " + patientId);
        appointmentCount++;
        Appointment appointment = new Appointment(String.format("APT-%03d", appointmentCount), patient, when, mode);
        patient.addAppointment(appointment);
        audit.record("APPOINTMENT_BOOKED", patientId, appointment.getAppointmentId() + " " + mode + " " + when);
        return appointment;
    }
}
