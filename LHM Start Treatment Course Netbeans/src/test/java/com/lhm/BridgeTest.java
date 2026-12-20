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

class BridgeTest {

    private LHMSystem system;
    private Patient omar;

    @BeforeEach
    void setUp() {
        system = SeedData.create();
        omar = system.registerPatient("P-2", "Omar Rahman", "o@example.com", "07700 900102", ChannelType.SMS);
    }

    @Test
    void preferredChannelIsUsedWhenOnline() {
        assertEquals("SMS", system.notifications().notify(omar, ch -> new TreatmentNotification(ch, "C", "hi")));
    }

    @Test
    void offlinePreferredChannelFallsBackToEmail() {
        system.notifications().getChannel(ChannelType.SMS).setOnline(false);
        assertEquals("EMAIL", system.notifications().notify(omar, ch -> new TreatmentNotification(ch, "C", "hi")));
    }

    @Test
    void everyChannelOfflineReportsFailure() {
        for (ChannelType t : ChannelType.values()) {
            system.notifications().getChannel(t).setOnline(false);
        }
        assertNull(system.notifications().notify(omar, ch -> new TreatmentNotification(ch, "C", "hi")));
    }

    @Test
    void sameAbstractionWorksOnAnyChannel() {
        Notification n = new PrescriptionNotification(new EmailChannel(), "Salbutamol", true);
        assertTrue(n.send(omar));
        n.setChannel(new SmsChannel());
        assertTrue(n.send(omar));
        assertTrue(n.compose(omar).contains("repeat prescription"));
    }
}
