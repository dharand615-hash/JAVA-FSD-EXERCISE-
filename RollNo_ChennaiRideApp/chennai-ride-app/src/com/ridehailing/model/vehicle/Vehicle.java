package com.ridehailing.model.vehicle;

import com.ridehailing.model.common.Money;

public abstract class Vehicle {
    private final String registrationNumber, model, colour;
    protected Vehicle(String reg, String model) {
        this(reg, model, "White");
    }
    protected Vehicle(String reg, String model, String colour) {
        if (reg == null || !reg.matches("TN-\\d{2}-[A-Z]{1,2}-\\d{4}") || model == null
            || model.isBlank() || colour == null || colour.isBlank())
            throw new IllegalArgumentException("Invalid vehicle details");
        registrationNumber = reg;
        this.model = model;
        this.colour = colour;
    }
    public abstract VehicleType getType();
    public abstract Money baseFare();
    public abstract Money perKmRate();
    public abstract Money perMinuteRate();
    public abstract Money minimumFare();
    public abstract int seatCapacity();
    public abstract int averageSpeedKmph();
    public abstract int peakSpeedKmph();
    public final Money calculateBaseFare(double km, long minutes) {
        return baseFare()
            .plus(perKmRate().times(km))
            .plus(perMinuteRate().times(minutes))
            .max(minimumFare());
    }
    public final long travelMinutes(double km, boolean peak, boolean congested) {
        double speed = peak ? peakSpeedKmph() * (congested ? 0.6 : 1) : averageSpeedKmph();
        return Math.max(1, (long) Math.ceil(60 * km / speed));
    }
    public final boolean equals(Object o) {
        return o instanceof Vehicle v && registrationNumber.equals(v.registrationNumber);
    }
    public final int hashCode() {
        return registrationNumber.hashCode();
    }
    public String toString() {
        return colour + " " + model + " " + registrationNumber;
    }
}
