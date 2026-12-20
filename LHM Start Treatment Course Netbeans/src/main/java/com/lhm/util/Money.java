package com.lhm.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Money is held as BigDecimal with two decimal places (GBP). */
public final class Money {

    public static final BigDecimal ZERO = of("0");

    private Money() {
    }

    public static BigDecimal of(String value) {
        return new BigDecimal(value).setScale(2, RoundingMode.HALF_UP);
    }

    public static BigDecimal round(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    public static String format(BigDecimal value) {
        return String.format("%,.2f", value);
    }
}
