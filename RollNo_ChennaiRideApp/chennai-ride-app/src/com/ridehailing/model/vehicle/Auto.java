package com.ridehailing.model.vehicle;

import com.ridehailing.model.common.Money;

public final class Auto extends Vehicle {
    public Auto(String reg, String model) {
        this(reg, model, "White");
    }
    public Auto(String reg, String model, String colour) {
        super(reg, model, colour);
    }
    public VehicleType getType() {
        return VehicleType.AUTO;
    }
    public int seatCapacity() {
        return getType().seats();
    }
    public Money baseFare() {
        return Money.of("25");
    }
    public Money perKmRate() {
        return Money.of("11");
    }
    public Money perMinuteRate() {
        return Money.of("1");
    }
    public Money minimumFare() {
        return Money.of("35");
    }
    public int averageSpeedKmph() {
        return 30;
    }
    public int peakSpeedKmph() {
        return 22;
    }
}
