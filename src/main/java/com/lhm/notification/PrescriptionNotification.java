package com.lhm.notification;

import com.lhm.model.Patient;

public class PrescriptionNotification extends Notification {
    private final String medicine;
    private final boolean repeatable;

    public PrescriptionNotification(NotificationChannel channel, String medicine, boolean repeatable) {
        super(channel);
        this.medicine = medicine;
        this.repeatable = repeatable;
    }

    @Override
    public String compose(Patient patient) {
        String kind = repeatable ? "repeat prescription" : "prescription";
        return "Dear " + patient.getName() + ", your " + kind + " for " + medicine + " is ready for collection.";
    }
}
