package com.lhm.notification;

import com.lhm.model.Patient;

public class EmailChannel extends NotificationChannel {
    public EmailChannel() { super("EMAIL"); }

    @Override
    protected String addressOf(Patient patient) { return patient.getEmail(); }
}
