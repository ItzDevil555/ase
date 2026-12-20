package com.lhm.service;

import java.util.ArrayList;
import java.util.List;

/** Append-only event list shared by the components. */
public class AuditTrail {

    private final List<String> entries = new ArrayList<>();

    public void record(String event, String reference, String detail) {
        entries.add(String.format("%03d %-22s %-8s %s", entries.size() + 1, event, reference, detail));
    }

    public List<String> getEntries() { return List.copyOf(entries); }
}
