package com.lhm.item;

import static com.lhm.ocl.Ocl.inv;
import static com.lhm.ocl.Ocl.pre;

import com.lhm.util.Money;
import java.math.BigDecimal;

/** The base fee covers 30 minutes; each started 15-minute block after that adds GBP 30. */
public class ConsultationItem extends TreatmentItem {

    private static final BigDecimal BLOCK_CHARGE = Money.of("30");

    private int minutes;

    public ConsultationItem(String itemId, String description, BigDecimal baseFee, int minutes) {
        super(itemId, description, baseFee);
        inv(minutes > 0, "PositiveDuration", "Duration must be greater than 0");
        this.minutes = minutes;
    }

    public void setMinutes(int minutes) {
        pre(minutes > 0, "PositiveDuration", "Duration must be greater than 0");
        this.minutes = minutes;
    }

    @Override
    public ItemCategory getCategory() { return ItemCategory.CONSULTATION; }

    @Override
    public BigDecimal getCost() {
        int extraBlocks = minutes <= 30 ? 0 : (minutes - 30 + 14) / 15;
        return Money.round(baseFee.add(BLOCK_CHARGE.multiply(BigDecimal.valueOf(extraBlocks))));
    }

    @Override
    public int getDurationMinutes() { return minutes; }
}
