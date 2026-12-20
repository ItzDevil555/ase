package com.lhm.model;

import static com.lhm.ocl.Ocl.inv;

import java.util.ArrayList;
import java.util.List;

public class Patient {

    private final String patientId;
    private final String name;
    private final String email;
    private final String phone;
    private final ChannelType preferredChannel;
    private final MedicalRecord record;          // composition, multiplicity 1
    private final List<Appointment> appointments = new ArrayList<>();
    private final List<InsurancePolicy> policies = new ArrayList<>();
    private final List<TreatmentCourse> courses = new ArrayList<>();

    public Patient(String patientId, String name, String email, String phone,
                   ChannelType preferredChannel, String... allergies) {
        inv(name != null && !name.isBlank() && email != null && email.contains("@"),
                "ValidPatientContact", "Name and e-mail are required");
        this.patientId = patientId;
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.preferredChannel = preferredChannel;
        this.record = new MedicalRecord(allergies);
    }

    public String getPatientId() { return patientId; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public ChannelType getPreferredChannel() { return preferredChannel; }
    public MedicalRecord getRecord() { return record; }

    public void addPolicy(InsurancePolicy policy) { policies.add(policy); }
    public List<InsurancePolicy> getPolicies() { return List.copyOf(policies); }
    public void addAppointment(Appointment appointment) { appointments.add(appointment); }
    public List<Appointment> getAppointments() { return List.copyOf(appointments); }
    public void addCourse(TreatmentCourse course) { courses.add(course); }
    public List<TreatmentCourse> getCourses() { return List.copyOf(courses); }
}
