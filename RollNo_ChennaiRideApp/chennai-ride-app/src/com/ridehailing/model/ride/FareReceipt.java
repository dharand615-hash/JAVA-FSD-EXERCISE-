package com.ridehailing.model.ride;

import com.ridehailing.model.common.Money;
import java.util.List;
import java.util.Locale;

public record FareReceipt(double km, long minutes, Money base, Money distance, Money time,
    Money minimumAdjustment, Money waiting, Money surge, Money night, Money coupon,
    List<OutstandingFee> fees) {
    public static final int GST_PERCENT = 5;
    public FareReceipt {
        fees = List.copyOf(fees);
    }
    public Money beforeSurge() {
        return base.plus(distance).plus(time).plus(minimumAdjustment);
    }
    public Money tripFare() {
        return beforeSurge().plus(waiting).plus(surge).plus(night);
    }
    public Money rideAmount() {
        return tripFare().minus(coupon);
    }
    public Money previousFees() {
        return fees.stream().map(OutstandingFee::amount).reduce(Money.ZERO, Money::plus);
    }
    public Money subtotal() {
        return rideAmount().plus(previousFees());
    }
    public Money gst() {
        return subtotal().percent(GST_PERCENT);
    }
    public Money total() {
        return subtotal().plus(gst());
    }
    public String toString() {
        StringBuilder b = new StringBuilder(String.format(Locale.US,
            "%.2f km / %d min%n  Base %s | distance %s | time %s | minimum adjustment %s%n  Before "
            + "surge %s | wait %s | surge %s | night %s%n  Trip %s | coupon -%s | previous fees "
            + "%s%n",
            km, minutes, base, distance, time, minimumAdjustment, beforeSurge(), waiting, surge,
            night, tripFare(), coupon, previousFees()));
        for (OutstandingFee fee : fees)
            b.append("    " + fee.reason() + " for " + fee.captain() + " " + fee.amount() + "\n");
        return b + "  Subtotal " + subtotal() + " | GST " + gst() + " | TOTAL " + total();
    }
}
