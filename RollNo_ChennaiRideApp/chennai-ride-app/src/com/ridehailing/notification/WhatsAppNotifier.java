package com.ridehailing.notification;

import com.ridehailing.model.user.User;

public final class WhatsAppNotifier implements Notifier {
    private final NotificationLog log;
    public WhatsAppNotifier(NotificationLog log) {
        this.log = log;
    }
    public void notify(User recipient, RideEvent event, String message) {
        if (handles(event))
            log.add(recipient, "WhatsApp " + event + " " + message);
    }
}
