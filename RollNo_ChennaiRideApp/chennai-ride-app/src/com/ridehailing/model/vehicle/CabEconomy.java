package com.ridehailing.model.vehicle;

import com.ridehailing.model.common.Money;

public final class CabEconomy extends Cab {
    public CabEconomy(String reg, String model) {
        this(reg, model, "White");
    }
    public CabEconomy(String reg, String model, String colour) {
        super(reg, model, colour);
    }
    public VehicleType getType() {
        return VehicleType.CAB_ECONOMY;
    }
    public int seatCapacity() {
        return getType().seats();
    }
    public Money baseFare() {
        return Money.of("50");
    }
    public Money perKmRate() {
        return Money.of("14");
    }
    public Money perMinuteRate() {
        return Money.of("1.50");
    }
    public Money minimumFare() {
        return Money.of("80");
    }
    public int luggageCapacity() {
        return 2;
    }
}
