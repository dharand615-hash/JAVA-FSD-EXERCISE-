package com.ridehailing.notification;

import com.ridehailing.model.user.User;

public final class SmsNotifier implements Notifier {
    private final NotificationLog log;
    public SmsNotifier(NotificationLog log) {
        this.log = log;
    }
    public void notify(User recipient, RideEvent event, String message) {
        if (handles(event))
            log.add(recipient, "Sms " + event + " " + message);
    }
    public boolean handles(RideEvent e) {
        return switch (e) {
            case CAPTAIN_ASSIGNED, RIDE_COMPLETED, PAYMENT_SUCCESS, PAYMENT_FAILED,
                RIDE_CANCELLED ->
                true;
            default -> false;
        };
    }
}
