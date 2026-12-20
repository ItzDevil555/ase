package com.lhm.service;

import com.lhm.model.Appointment;
import com.lhm.model.AppointmentMode;
import com.lhm.model.ChannelType;
import com.lhm.model.Patient;
import java.time.LocalDate;

public interface IPatientAdmin {
    Patient registerPatient(String id, String name, String email, String phone, ChannelType channel, String... allergies);

    Patient findPatient(String id);

    Appointment bookAppointment(String patientId, LocalDate when, AppointmentMode mode);
}
