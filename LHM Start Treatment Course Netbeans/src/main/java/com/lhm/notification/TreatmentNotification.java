package com.lhm.notification;

import com.lhm.model.Patient;

public class TreatmentNotification extends Notification {
    private final String courseId;
    private final String text;

    public TreatmentNotification(NotificationChannel channel, String courseId, String text) {
        super(channel);
        this.courseId = courseId;
        this.text = text;
    }

    @Override
    public String compose(Patient patient) {
        return "Dear " + patient.getName() + ", treatment course " + courseId + ": " + text;
    }
}
