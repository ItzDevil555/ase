package com.lhm;

import static org.junit.jupiter.api.Assertions.*;

import com.lhm.item.*;
import com.lhm.model.*;
import com.lhm.notification.*;
import com.lhm.ocl.Ocl;
import com.lhm.service.*;
import com.lhm.util.Money;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ItemCostTest {

    @Test
    void procedureAddsComplexityUpliftAndSurgeonFees() {
        Surgeon rossi = new Surgeon("S", "Dr S", "Ortho", Money.of("500"), 2);
        ProcedureItem p = new ProcedureItem("I", "Arthroscopy", Money.of("1800"), 3, List.of(rossi));
        assertEquals(Money.of("2840.00"), p.getCost());   // 1800 + 30% + 500
    }

    @Test
    void consultationChargesPerStartedQuarterHourAfterThirtyMinutes() {
        assertEquals(Money.of("150.00"), new ConsultationItem("I", "c", Money.of("150"), 30).getCost());
        assertEquals(Money.of("180.00"), new ConsultationItem("I", "c", Money.of("150"), 45).getCost());
        assertEquals(Money.of("180.00"), new ConsultationItem("I", "c", Money.of("150"), 31).getCost());
    }

    @Test
    void medicineMultipliesUnitPriceByPacks() {
        assertEquals(Money.of("25.00"), new MedicineItem("I", "m", Money.of("12.50"), "ibuprofen", 2, false).getCost());
    }

    @Test
    void externalServiceAddsProviderCharge() {
        assertEquals(Money.of("460.00"), new ExternalServiceItem("I", "MRI", Money.of("400"), "P", Money.of("60")).getCost());
    }

    @Test
    void moneyRoundsHalfUpToTwoDecimals() {
        assertEquals(Money.of("0.13"), Money.round(new BigDecimal("0.125")));
    }
}
