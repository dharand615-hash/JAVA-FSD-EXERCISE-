package com.ridehailing.model.vehicle;

import com.ridehailing.model.common.Money;

public final class CabPremium extends Cab {
    public CabPremium(String reg, String model) {
        this(reg, model, "White");
    }
    public CabPremium(String reg, String model, String colour) {
        super(reg, model, colour);
    }
    public VehicleType getType() {
        return VehicleType.CAB_PREMIUM;
    }
    public int seatCapacity() {
        return getType().seats();
    }
    public Money baseFare() {
        return Money.of("80");
    }
    public Money perKmRate() {
        return Money.of("20");
    }
    public Money perMinuteRate() {
        return Money.of("2");
    }
    public Money minimumFare() {
        return Money.of("150");
    }
    public int averageSpeedKmph() {
        return 42;
    }
    public int luggageCapacity() {
        return 4;
    }
}
