package com.lhm.notification;

import com.lhm.model.AppointmentMode;
import com.lhm.model.Patient;
import java.time.LocalDate;

public class AppointmentNotification extends Notification {
    private final LocalDate when;
    private final AppointmentMode mode;

    public AppointmentNotification(NotificationChannel channel, LocalDate when, AppointmentMode mode) {
        super(channel);
        this.when = when;
        this.mode = mode;
    }

    @Override
    public String compose(Patient patient) {
        return "Dear " + patient.getName() + ", your " + mode.name().toLowerCase().replace('_', ' ')
                + " appointment is on " + when + ".";
    }
}
