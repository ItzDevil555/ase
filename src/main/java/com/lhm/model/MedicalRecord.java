package com.lhm.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/** Owned by exactly one Patient (composition, multiplicity 1). */
public class MedicalRecord {

    private final Set<String> allergies = new TreeSet<>();
    private final List<HistoryEntry> entries = new ArrayList<>();

    public MedicalRecord(String... allergies) {
        for (String allergy : allergies) {
            this.allergies.add(allergy.trim().toLowerCase(Locale.ROOT));
        }
    }

    public boolean hasAllergy(String ingredient) {
        return allergies.contains(ingredient.trim().toLowerCase(Locale.ROOT));
    }

    public Set<String> getAllergies() {
        return Set.copyOf(allergies);
    }

    public void addEntry(LocalDate date, String category, String description) {
        entries.add(new HistoryEntry(date, category, description));
    }

    /** Entries grouped by category inside an optional date window (null means open). */
    public Map<String, List<HistoryEntry>> history(LocalDate start, LocalDate end) {
        Map<String, List<HistoryEntry>> grouped = new LinkedHashMap<>();
        entries.stream()
                .sorted(Comparator.comparing(HistoryEntry::date))
                .filter(e -> (start == null || !e.date().isBefore(start)) && (end == null || !e.date().isAfter(end)))
                .forEach(e -> grouped.computeIfAbsent(e.category(), k -> new ArrayList<>()).add(e));
        return grouped;
    }
}
