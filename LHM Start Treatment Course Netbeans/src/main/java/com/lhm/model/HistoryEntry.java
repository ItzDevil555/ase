package com.lhm.model;

import java.time.LocalDate;

public record HistoryEntry(LocalDate date, String category, String description) {
}
