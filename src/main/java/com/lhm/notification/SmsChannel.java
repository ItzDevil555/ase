package com.lhm.notification;

import com.lhm.model.Patient;

public class SmsChannel extends NotificationChannel {
    public SmsChannel() { super("SMS"); }

    @Override
    protected String addressOf(Patient patient) { return patient.getPhone(); }
}
