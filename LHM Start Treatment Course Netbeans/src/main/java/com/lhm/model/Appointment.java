package com.lhm.model;

import java.time.LocalDate;

public class Appointment {

    private final String appointmentId;
    private final Patient patient;
    private final LocalDate when;
    private final AppointmentMode mode;

    public Appointment(String appointmentId, Patient patient, LocalDate when, AppointmentMode mode) {
        this.appointmentId = appointmentId;
        this.patient = patient;
        this.when = when;
        this.mode = mode;
    }

    public String getAppointmentId() { return appointmentId; }
    public Patient getPatient() { return patient; }
    public LocalDate getWhen() { return when; }
    public AppointmentMode getMode() { return mode; }
}
