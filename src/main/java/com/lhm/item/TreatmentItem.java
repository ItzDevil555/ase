package com.lhm.item;

import static com.lhm.ocl.Ocl.inv;

import java.math.BigDecimal;

public abstract class TreatmentItem {

    private final String itemId;
    private final String description;
    protected final BigDecimal baseFee;

    protected TreatmentItem(String itemId, String description, BigDecimal baseFee) {
        inv(baseFee.signum() > 0, "PositiveBaseFee", "Base fee must be greater than 0");
        this.itemId = itemId;
        this.description = description;
        this.baseFee = baseFee;
    }

    public String getItemId() { return itemId; }
    public String getDescription() { return description; }

    public boolean needsAllergyCheck() { return false; }

    public abstract ItemCategory getCategory();

    public abstract BigDecimal getCost();

    public abstract int getDurationMinutes();
}
