package com.ridehailing.service;

import com.ridehailing.model.common.Location;
import com.ridehailing.model.common.Money;
import com.ridehailing.model.common.ServiceArea;
import com.ridehailing.model.ride.FareReceipt;
import com.ridehailing.model.ride.OutstandingFee;
import com.ridehailing.model.ride.Ride;
import com.ridehailing.model.vehicle.Vehicle;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;

public final class FareService {
    public BigDecimal surge(Location pickup, LocalDateTime at, int open, int supply) {
        BigDecimal factor = BigDecimal.ONE;
        if (ServiceArea.peak(at))
            factor = factor.add(new BigDecimal(ServiceArea.hotspot(pickup) ? "0.4" : "0.1"));
        int excess = open + 1 - supply;
        if (supply == 0)
            factor = factor.add(new BigDecimal("0.5"));
        else if (excess > 0)
            factor = factor.add(BigDecimal.valueOf(excess)
                    .multiply(new BigDecimal("0.25"))
                    .divide(BigDecimal.valueOf(supply), 12, RoundingMode.HALF_UP));
        return factor.min(BigDecimal.valueOf(2)).setScale(1, RoundingMode.HALF_UP);
    }
    public long minutes(Vehicle v, Location from, Location to, LocalDateTime at) {
        return v.travelMinutes(from.distanceTo(to), ServiceArea.peak(at),
            ServiceArea.congested(from) || ServiceArea.congested(to));
    }
    public FareReceipt receipt(Vehicle v, double km, long min, long wait, BigDecimal factor,
        LocalDateTime start, String code, List<OutstandingFee> fees) {
        Money distance = v.perKmRate().times(km), time = v.perMinuteRate().times(min);
        Money fare = v.calculateBaseFare(km, min);
        Money adjustment = fare.minus(v.baseFare().plus(distance).plus(time));
        Money waiting = Money.of(Math.max(0, wait - 3));
        Money surge = fare.times(factor.subtract(BigDecimal.ONE));
        Money night = start.getHour() >= 23 || start.getHour() < 5 ? fare.plus(surge).percent(20)
                                                                   : Money.ZERO;
        Money trip = fare.plus(waiting).plus(surge).plus(night);
        Money coupon = "FIRSTRIDE".equals(code) && !trip.isLessThan(Money.of(100))
            ? Money.of(50).min(trip.minus(v.minimumFare()))
            : Money.ZERO;
        return new FareReceipt(
            km, min, v.baseFare(), distance, time, adjustment, waiting, surge, night, coupon, fees);
    }
    public FareReceipt finalBill(Ride r) {
        return receipt(r.captain().getVehicle(), r.actualDistanceKm(), r.tripMinutes(),
            r.waitMinutes(), r.estimate().surge(), r.started(), r.request().coupon(),
            r.customer().fees());
    }
}
