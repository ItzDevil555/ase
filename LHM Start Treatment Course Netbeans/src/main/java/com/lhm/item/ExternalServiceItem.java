package com.lhm.item;

import static com.lhm.ocl.Ocl.inv;

import com.lhm.util.Money;
import java.math.BigDecimal;

/** A service from another hospital; the provider adds its own charge. */
public class ExternalServiceItem extends TreatmentItem {

    private final String provider;
    private final BigDecimal providerCharge;

    public ExternalServiceItem(String itemId, String description, BigDecimal baseFee, String provider,
                               BigDecimal providerCharge) {
        super(itemId, description, baseFee);
        inv(providerCharge.signum() >= 0, "NonNegativeProviderCharge", "Provider charge cannot be negative");
        this.provider = provider;
        this.providerCharge = providerCharge;
    }

    public String getProvider() { return provider; }

    @Override
    public ItemCategory getCategory() { return ItemCategory.EXTERNAL; }

    @Override
    public BigDecimal getCost() { return Money.round(baseFee.add(providerCharge)); }

    @Override
    public int getDurationMinutes() { return 90; }
}
