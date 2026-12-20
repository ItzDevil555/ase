package com.lhm.service;

import com.lhm.model.ChannelType;
import com.lhm.model.Patient;
import com.lhm.notification.EmailChannel;
import com.lhm.notification.Notification;
import com.lhm.notification.NotificationChannel;
import com.lhm.notification.PortalChannel;
import com.lhm.notification.SmsChannel;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

public class NotificationServiceComponent implements INotificationService {

    private static final List<ChannelType> FALLBACK_ORDER =
            List.of(ChannelType.EMAIL, ChannelType.PORTAL, ChannelType.SMS);

    private final Map<ChannelType, NotificationChannel> channels = new EnumMap<>(ChannelType.class);
    private final AuditTrail audit;

    public NotificationServiceComponent(AuditTrail audit) {
        this.audit = audit;
        channels.put(ChannelType.EMAIL, new EmailChannel());
        channels.put(ChannelType.SMS, new SmsChannel());
        channels.put(ChannelType.PORTAL, new PortalChannel());
    }

    public NotificationChannel getChannel(ChannelType type) { return channels.get(type); }

    @Override
    public String notify(Patient patient, Function<NotificationChannel, Notification> factory) {
        NotificationChannel preferred = channels.get(patient.getPreferredChannel());
        Notification notification = factory.apply(preferred);
        if (!preferred.isAvailable()) {
            for (ChannelType type : FALLBACK_ORDER) {
                if (channels.get(type).isAvailable()) {
                    notification.setChannel(channels.get(type));   // runtime Bridge swap
                    break;
                }
            }
        }
        String kind = notification.getClass().getSimpleName().replace("Notification", "").toUpperCase();
        if (notification.send(patient)) {
            String used = notification.getChannel().getName();
            audit.record("NOTIFICATION_SENT", patient.getPatientId(), kind + " via " + used);
            return used;
        }
        audit.record("NOTIFICATION_FAILED", patient.getPatientId(), kind);
        return null;
    }
}
