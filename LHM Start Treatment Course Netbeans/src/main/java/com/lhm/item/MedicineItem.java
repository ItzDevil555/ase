package com.lhm.item;

import static com.lhm.ocl.Ocl.inv;

import com.lhm.util.Money;
import java.math.BigDecimal;

public class MedicineItem extends TreatmentItem {

    private final String ingredient;
    private final int packs;
    private final boolean repeatable;

    public MedicineItem(String itemId, String description, BigDecimal unitPrice, String ingredient,
                        int packs, boolean repeatable) {
        super(itemId, description, unitPrice);
        inv(packs >= 1, "ValidPackCount", "At least one pack is required");
        this.ingredient = ingredient;
        this.packs = packs;
        this.repeatable = repeatable;
    }

    public String getIngredient() { return ingredient; }
    public boolean isRepeatable() { return repeatable; }

    @Override
    public boolean needsAllergyCheck() { return true; }

    @Override
    public ItemCategory getCategory() { return ItemCategory.MEDICINE; }

    @Override
    public BigDecimal getCost() { return Money.round(baseFee.multiply(BigDecimal.valueOf(packs))); }

    @Override
    public int getDurationMinutes() { return 10; }
}
