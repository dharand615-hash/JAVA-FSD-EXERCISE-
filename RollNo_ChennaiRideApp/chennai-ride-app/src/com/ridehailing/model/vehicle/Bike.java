package com.ridehailing.model.vehicle;

import com.ridehailing.model.common.Money;

public final class Bike extends Vehicle {
    public Bike(String reg, String model) {
        this(reg, model, "White");
    }
    public Bike(String reg, String model, String colour) {
        super(reg, model, colour);
    }
    public VehicleType getType() {
        return VehicleType.BIKE;
    }
    public int seatCapacity() {
        return getType().seats();
    }
    public Money baseFare() {
        return Money.of("15");
    }
    public Money perKmRate() {
        return Money.of("5");
    }
    public Money perMinuteRate() {
        return Money.of("0.50");
    }
    public Money minimumFare() {
        return Money.of("25");
    }
    public int averageSpeedKmph() {
        return 35;
    }
    public int peakSpeedKmph() {
        return 28;
    }
}
