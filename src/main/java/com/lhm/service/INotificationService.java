package com.lhm.service;

import com.lhm.model.Patient;
import com.lhm.notification.Notification;
import com.lhm.notification.NotificationChannel;
import java.util.function.Function;

public interface INotificationService {
    /** Returns the name of the channel used, or null when nothing could be delivered. */
    String notify(Patient patient, Function<NotificationChannel, Notification> factory);
}
