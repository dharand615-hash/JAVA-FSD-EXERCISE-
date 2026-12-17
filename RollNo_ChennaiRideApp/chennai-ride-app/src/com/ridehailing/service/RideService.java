package com.ridehailing.service;

import com.ridehailing.exception.ActiveRideExistsException;
import com.ridehailing.exception.InvalidBookingException;
import com.ridehailing.exception.InvalidOtpException;
import com.ridehailing.exception.InvalidRideStatusException;
import com.ridehailing.exception.NoCaptainAvailableException;
import com.ridehailing.exception.PaymentPendingException;
import com.ridehailing.exception.RideHailingException;
import com.ridehailing.model.common.Location;
import com.ridehailing.model.common.ServiceArea;
import com.ridehailing.model.payment.PaymentMethod;
import com.ridehailing.model.ride.CancellationReason;
import com.ridehailing.model.ride.CancellationReason.Party;
import com.ridehailing.model.ride.FareEstimate;
import com.ridehailing.model.ride.Ride;
import com.ridehailing.model.ride.RideRequest;
import com.ridehailing.model.ride.RideStatus;
import com.ridehailing.model.user.Captain;
import com.ridehailing.model.user.Customer;
import com.ridehailing.model.vehicle.Vehicle;
import com.ridehailing.model.vehicle.VehicleType;
import com.ridehailing.notification.Notifier;
import com.ridehailing.notification.RideEvent;
import com.ridehailing.time.SimulatedClock;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class RideService {
    private final SimulatedClock clock;
    private final CaptainService fleet;
    private final MatchingService matching;
    private final FareService fares;
    private final PaymentService payments;
    private final List<Notifier> channels;
    private final Random random;
    private final List<Ride> rides = new ArrayList<>();
    public RideService(SimulatedClock clock, CaptainService fleet, MatchingService matching,
        FareService fares, PaymentService payments, List<Notifier> channels, Random random) {
        this.clock = clock;
        this.fleet = fleet;
        this.matching = matching;
        this.fares = fares;
        this.payments = payments;
        this.channels = List.copyOf(channels);
        this.random = random;
    }
    public List<Ride> all() {
        return List.copyOf(rides);
    }
    private void send(Ride r, RideEvent event, String text) {
        for (Notifier n : channels)
            if (n.handles(event)) {
                String message = r.getId() + " " + text;
                n.notify(r.customer(), event, message);
                if (r.captain() != null)
                    n.notify(r.captain(), event, message);
            }
    }
    public FareEstimate estimate(
        Customer c, Location p, Location d, VehicleType type, String coupon) {
        int open = (int) rides.stream()
                       .filter(r
                           -> r.status() == RideStatus.REQUESTED && r.request().type() == type
                               && p.isWithinKm(r.request().pickup(), 7.5))
                       .count();
        int supply =
            (int) fleet.all()
                .stream()
                .filter(a
                    -> a.status().canReceiveOffers() && !a.freeSince().isAfter(clock.now())
                        && a.getVehicle().getType() == type && p.isWithinKm(a.getLocation(), 7.5))
                .count();
        BigDecimal factor = fares.surge(p, clock.now(), open, supply);
        Vehicle v = type.rateCard();
        long minutes = fares.minutes(v, p, d, clock.now());
        return new FareEstimate(factor, minutes,
            fares.receipt(v, p.distanceTo(d), minutes, 0, factor, clock.now(), coupon, c.fees())
                .total());
    }
    public Ride bookRide(Customer c, Location p, Location d, VehicleType t, int seats)
        throws RideHailingException {
        return bookRide(c, p, d, t, seats, PaymentMethod.CASH);
    }
    public Ride bookRide(Customer c, Location p, Location d, VehicleType t, int seats,
        PaymentMethod method) throws RideHailingException {
        return bookRide(c, p, d, t, seats, method, null);
    }
    public Ride bookRide(Customer c, Location p, Location d, VehicleType t, int seats,
        PaymentMethod method, String code) throws RideHailingException {
        ServiceArea.requireInside(p);
        ServiceArea.requireInside(d);
        if (p.distanceTo(d) < 0.5 || p.distanceTo(d) > 60)
            throw new InvalidBookingException("Trip must be 0.5 to 60 km");
        for (Ride r : c.getRideHistory()) {
            if (r.status().isActive())
                throw new ActiveRideExistsException("Finish current ride first");
            if (r.status() == RideStatus.PAYMENT_PENDING)
                throw new PaymentPendingException("Pay outstanding ride " + r.getId() + " first");
        }
        if (!t.canCarry(seats) || method == null)
            throw new InvalidBookingException("Invalid passenger count or payment method");
        if (!p.isWithinKm(c.getLocation(), 1))
            throw new InvalidBookingException("Pickup more than 1 km away");
        if (code != null && (!"FIRSTRIDE".equals(code) || c.hasUsed(code)))
            throw new InvalidBookingException("Unknown or used coupon");
        RideRequest request = new RideRequest(c, p, d, t, seats, method, code, clock.now());
        Ride r = new Ride(request, estimate(c, p, d, t, code), random);
        rides.add(r);
        c.recordRide(r);
        send(r, RideEvent.REQUESTED, "Searching");
        return r;
    }
    public void dispatch(Ride r) throws RideHailingException {
        dispatch(r, null);
    }
    public void dispatch(Ride r, java.util.function.Predicate<Captain> manual)
        throws RideHailingException {
        try {
            matching.dispatch(r, manual);
            send(r, RideEvent.CAPTAIN_ASSIGNED, r.captain() + " ETA " + r.eta().toLocalTime());
        } catch (NoCaptainAvailableException e) {
            send(r, RideEvent.RIDE_CANCELLED, e.getMessage());
            throw e;
        }
    }
    public void captainCancels(Ride r) throws RideHailingException {
        r.release(clock.now());
        dispatch(r);
    }
    public void arrive(Ride r) throws RideHailingException {
        if (r.status() != RideStatus.CAPTAIN_ASSIGNED || clock.now().isBefore(r.eta()))
            throw new InvalidRideStatusException("Pickup not due");
        r.captain().reachPickup(r.request().pickup());
        r.markArrived(clock.now());
        send(r, RideEvent.CAPTAIN_ARRIVED, "Ready");
    }
    public void start(Ride r, int otp) throws RideHailingException {
        if (r.status() != RideStatus.CAPTAIN_ARRIVED)
            throw new InvalidRideStatusException("Captain has not arrived");
        try {
            r.start(otp, clock.now(),
                fares.minutes(
                    r.captain().getVehicle(), r.request().pickup(), r.drop(), clock.now()));
            send(r, RideEvent.RIDE_STARTED, "On the way");
        } catch (InvalidOtpException e) {
            if (e.getAttemptsLeft() == 0)
                send(r, RideEvent.RIDE_CANCELLED, "OTP failed");
            throw e;
        }
    }
    public void changeDestination(Ride r, Location d) throws RideHailingException {
        ServiceArea.requireInside(d);
        Location from = r.position(clock.now());
        r.changeDestination(
            d, clock.now(), fares.minutes(r.captain().getVehicle(), from, d, clock.now()));
        send(r, RideEvent.DESTINATION_CHANGED, d.toString());
    }
    public void cancel(Ride r, CancellationReason why, Party party) throws RideHailingException {
        r.cancel(why, party, r.cancellationFee(why, clock.now()), clock.now());
        send(r, RideEvent.RIDE_CANCELLED, why + " " + r.fee());
    }
    public String endEarly(Ride r) throws RideHailingException {
        r.endEarly(clock.now());
        return finish(r);
    }
    public String finish(Ride r) throws RideHailingException {
        r.reachDestination(clock.now());
        r.issueReceipt(fares.finalBill(r));
        return pay(r, r.request().method());
    }
    public String pay(Ride r, PaymentMethod method) throws RideHailingException {
        String result = payments.collect(r, method);
        if (r.status() == RideStatus.COMPLETED) {
            send(r, RideEvent.PAYMENT_SUCCESS, result);
            send(r, RideEvent.RIDE_COMPLETED, "Thank you");
        } else
            send(r, RideEvent.PAYMENT_FAILED, result);
        return result;
    }
}
