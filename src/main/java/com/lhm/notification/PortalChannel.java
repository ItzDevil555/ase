package com.lhm.notification;

import com.lhm.model.Patient;

public class PortalChannel extends NotificationChannel {
    public PortalChannel() { super("PORTAL"); }

    @Override
    protected String addressOf(Patient patient) { return "portal:" + patient.getPatientId(); }
}
