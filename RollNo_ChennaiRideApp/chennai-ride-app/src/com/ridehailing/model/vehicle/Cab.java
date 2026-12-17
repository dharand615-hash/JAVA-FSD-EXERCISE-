package com.ridehailing.model.vehicle;

public abstract class Cab extends Vehicle {
    protected Cab(String reg, String model, String colour) {
        super(reg, model, colour);
    }
    public int averageSpeedKmph() {
        return 40;
    }
    public int peakSpeedKmph() {
        return 32;
    }
    public abstract int luggageCapacity();
    public final boolean hasAirConditioning() {
        return true;
    }
    public String toString() {
        return super.toString() + " AC, bags: " + luggageCapacity();
    }
}
