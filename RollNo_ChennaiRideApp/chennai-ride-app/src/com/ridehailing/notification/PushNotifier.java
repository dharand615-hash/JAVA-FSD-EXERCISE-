package com.ridehailing.notification;

import com.ridehailing.model.user.User;

public final class PushNotifier implements Notifier {
    private final NotificationLog log;
    public PushNotifier(NotificationLog log) {
        this.log = log;
    }
    public void notify(User recipient, RideEvent event, String message) {
        if (handles(event))
            log.add(recipient, "Push " + event + " " + message);
    }
}
