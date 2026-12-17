package com.ridehailing.model.vehicle;

import com.ridehailing.model.common.Money;

public enum VehicleType {
    BIKE("Bike", 1, 20, 25),
    AUTO("Auto", 3, 30, 30),
    CAB_ECONOMY("Cab Economy", 4, 30, 40),
    CAB_PREMIUM("Cab Premium", 6, 30, 50);
    private final String label;
    private final int seats;
    private final Money late, noShow;
    VehicleType(String label, int seats, int late, int noShow) {
        this.label = label;
        this.seats = seats;
        this.late = Money.of(late);
        this.noShow = Money.of(noShow);
    }
    public boolean canCarry(int n) {
        return n > 0 && n <= seats;
    }
    public int seats() {
        return seats;
    }
    public Money lateFee() {
        return late;
    }
    public Money noShowFee() {
        return noShow;
    }
    public String toString() {
        return label;
    }
    public Vehicle rateCard() {
        String reg = "TN-00-X-0000";
        return switch (this) {
            case BIKE -> new Bike(reg, label);
            case AUTO -> new Auto(reg, label);
            case CAB_ECONOMY -> new CabEconomy(reg, label);
            case CAB_PREMIUM -> new CabPremium(reg, label);
        };
    }
}
