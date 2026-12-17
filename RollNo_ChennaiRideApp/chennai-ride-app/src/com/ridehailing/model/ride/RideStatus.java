package com.ridehailing.model.ride;

public enum RideStatus {
    REQUESTED("Searching", true),
    CAPTAIN_ASSIGNED("Assigned", true),
    CAPTAIN_ARRIVED("At pickup", true),
    IN_PROGRESS("Travelling", true),
    PAYMENT_PENDING("Unpaid", false),
    COMPLETED("Paid", false),
    CANCELLED("Cancelled", false);
    private final String label;
    private final boolean active;
    RideStatus(String label, boolean active) {
        this.label = label;
        this.active = active;
    }
    public boolean isActive() {
        return active;
    }
    public String label() {
        return label;
    }
    public boolean canBeCancelled() {
        return active && this != IN_PROGRESS;
    }
}
