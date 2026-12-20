package com.lhm.notification;

import static com.lhm.ocl.Ocl.inv;

import com.lhm.model.Patient;

/** Abstraction side of the Bridge. It holds a reference to its channel. */
public abstract class Notification {

    private NotificationChannel channel;

    protected Notification(NotificationChannel channel) {
        inv(channel != null, "OneChannel", "A notification needs a channel");
        this.channel = channel;
    }

    public NotificationChannel getChannel() { return channel; }

    public void setChannel(NotificationChannel channel) {
        inv(channel != null, "OneChannel", "A notification needs a channel");
        this.channel = channel;
    }

    public abstract String compose(Patient patient);

    public boolean send(Patient patient) {
        return channel.deliver(patient, compose(patient));
    }
}
