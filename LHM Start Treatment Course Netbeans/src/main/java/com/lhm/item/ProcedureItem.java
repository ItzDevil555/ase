package com.lhm.item;

import static com.lhm.ocl.Ocl.inv;

import com.lhm.model.Surgeon;
import com.lhm.util.Money;
import java.math.BigDecimal;
import java.util.List;

/** Operations and vaccinations: +15% per complexity level above 1, plus each surgeon's fee. */
public class ProcedureItem extends TreatmentItem {

    private static final BigDecimal UPLIFT_PER_LEVEL = new BigDecimal("0.15");

    private final int complexity;
    private final List<Surgeon> surgeons;

    public ProcedureItem(String itemId, String description, BigDecimal baseFee, int complexity, List<Surgeon> surgeons) {
        super(itemId, description, baseFee);
        inv(complexity >= 1 && complexity <= 5, "ValidComplexity", "Complexity must be between 1 and 5");
        this.complexity = complexity;
        this.surgeons = List.copyOf(surgeons);
    }

    @Override
    public ItemCategory getCategory() { return ItemCategory.PROCEDURE; }

    @Override
    public BigDecimal getCost() {
        BigDecimal uplift = baseFee.multiply(UPLIFT_PER_LEVEL).multiply(BigDecimal.valueOf(complexity - 1));
        BigDecimal team = surgeons.stream().map(Surgeon::getTheatreFee).reduce(BigDecimal.ZERO, BigDecimal::add);
        return Money.round(baseFee.add(uplift).add(team));
    }

    @Override
    public int getDurationMinutes() { return 45 * complexity; }
}
