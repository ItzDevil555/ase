package com.lhm.notification;

import com.lhm.model.Patient;
import java.util.ArrayList;
import java.util.List;

/** Implementor side of the Bridge. */
public abstract class NotificationChannel {

    public record Delivery(String address, String message) {
    }

    private final String name;
    private boolean online = true;
    private final List<Delivery> outbox = new ArrayList<>();

    protected NotificationChannel(String name) {
        this.name = name;
    }

    public String getName() { return name; }
    public boolean isAvailable() { return online; }
    public void setOnline(boolean online) { this.online = online; }
    public List<Delivery> getOutbox() { return List.copyOf(outbox); }

    protected abstract String addressOf(Patient patient);

    public boolean deliver(Patient patient, String message) {
        if (!online) {
            return false;
        }
        outbox.add(new Delivery(addressOf(patient), message));
        return true;
    }
}
