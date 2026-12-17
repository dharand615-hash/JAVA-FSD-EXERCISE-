package com.ridehailing.model.ride;

import com.ridehailing.exception.CaptainNotEligibleException;
import com.ridehailing.exception.InvalidOtpException;
import com.ridehailing.exception.InvalidRideStatusException;
import com.ridehailing.exception.RideHailingException;
import com.ridehailing.model.common.Location;
import com.ridehailing.model.common.Money;
import com.ridehailing.model.common.ServiceArea;
import com.ridehailing.model.payment.PaymentMethod;
import com.ridehailing.model.ride.CancellationReason.Party;
import com.ridehailing.model.user.Captain;
import com.ridehailing.model.user.Customer;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;

public final class Ride {
    private static int next = 5001;
    private final String id = "RIDE-" + next++;
    private final RideRequest request;
    private final FareEstimate estimate;
    private final int otp;
    private final List<TimelineEntry> timeline = new ArrayList<>();
    private final List<String> offers = new ArrayList<>();
    private final Set<Captain> excluded = new HashSet<>();
    private RideStatus status = RideStatus.REQUESTED;
    private Captain captain;
    private LocalDateTime assigned, eta, arrived, started, legStart, expected, ended;
    private Location legOrigin, drop;
    private double previousKm;
    private int wrong, rejections;
    public int rejections() {
        return rejections;
    }
    private boolean changed, captainRated, customerRated;
    private FareReceipt receipt;
    private Money fee = Money.ZERO;
    private CancellationReason reason;
    public Ride(RideRequest request, FareEstimate estimate, Random random) {
        this.request = request;
        this.estimate = estimate;
        otp = 1000 + random.nextInt(9000);
        legOrigin = request.pickup();
        drop = request.drop();
        log(request.requestedAt(), status, legOrigin + " to " + drop);
    }
    private void log(LocalDateTime at, RideStatus state, String note) {
        status = state;
        timeline.add(new TimelineEntry(at, state, note));
    }
    private void require(LocalDateTime at, RideStatus... valid) throws InvalidRideStatusException {
        if (!List.of(valid).contains(status)
            || at.isBefore(timeline.get(timeline.size() - 1).time()))
            throw new InvalidRideStatusException(id + " cannot do that at " + at + " in " + status);
    }
    public String getId() {
        return id;
    }
    public RideRequest request() {
        return request;
    }
    public Customer customer() {
        return request.customer();
    }
    public Captain captain() {
        return captain;
    }
    public RideStatus status() {
        return status;
    }
    public FareEstimate estimate() {
        return estimate;
    }
    public LocalDateTime eta() {
        return eta;
    }
    public LocalDateTime expected() {
        return expected;
    }
    public LocalDateTime started() {
        return started;
    }
    public Location drop() {
        return drop;
    }
    public FareReceipt receipt() {
        return receipt;
    }
    public Money fee() {
        return fee;
    }
    public CancellationReason reason() {
        return reason;
    }
    public String timelineAsText() {
        return timeline.stream().map(TimelineEntry::toString).collect(Collectors.joining("\n"));
    }
    public List<String> offers() {
        return List.copyOf(offers);
    }
    public boolean excluded(Captain c) {
        return excluded.contains(c);
    }
    public void reject(Captain c) {
        if (status != RideStatus.REQUESTED)
            throw new IllegalStateException("No open offer");
        decline(c, "trip too long");
    }
    public void decline(Captain c, String reason) {
        if (status != RideStatus.REQUESTED || !excluded.add(c))
            throw new IllegalStateException("No open offer");
        rejections++;
        offers.add(c + " declined: " + reason);
    }
    public void assignCaptain(Captain c, LocalDateTime at, LocalDateTime eta)
        throws RideHailingException {
        require(at, RideStatus.REQUESTED);
        if (c.getVehicle().getType() != request.type() || excluded(c) || eta.isBefore(at))
            throw new CaptainNotEligibleException("Invalid assignment");
        c.acceptRide(id, at);
        captain = c;
        assigned = at;
        this.eta = eta;
        offers.add(c + " accepted");
        log(at, RideStatus.CAPTAIN_ASSIGNED, c + " ETA " + eta.toLocalTime());
    }
    public void release(LocalDateTime at) throws InvalidRideStatusException {
        require(at, RideStatus.CAPTAIN_ASSIGNED, RideStatus.CAPTAIN_ARRIVED);
        excluded.add(captain);
        captain.finishRide(captain.getLocation(), at);
        log(at, RideStatus.REQUESTED, captain + " withdrew, rematching");
        captain = null;
        assigned = eta = arrived = null;
        wrong = 0;
    }
    public void markArrived(LocalDateTime at) throws InvalidRideStatusException {
        require(at, RideStatus.CAPTAIN_ASSIGNED);
        if (at.isBefore(eta) || !captain.getLocation().isWithinMeters(request.pickup(), 100))
            throw new InvalidRideStatusException("Pickup not reached yet");
        arrived = at;
        log(at, RideStatus.CAPTAIN_ARRIVED, "Captain at pickup");
    }
    public int revealOtpTo(Customer c) {
        if (!customer().equals(c))
            throw new IllegalArgumentException("Private OTP");
        return otp;
    }
    public void start(int code, LocalDateTime at, long minutes) throws RideHailingException {
        require(at, RideStatus.CAPTAIN_ARRIVED);
        if (code != otp) {
            wrong++;
            log(at, status, "Incorrect OTP");
            if (wrong == 3)
                cancel(CancellationReason.OTP_FAILED, Party.SYSTEM, Money.ZERO, at);
            throw new InvalidOtpException(3 - wrong);
        }
        if (minutes < 1)
            throw new IllegalArgumentException("Invalid duration");
        started = legStart = at;
        expected = at.plusMinutes(minutes);
        log(at, RideStatus.IN_PROGRESS, "OTP verified, due " + expected.toLocalTime());
    }
    public Location position(LocalDateTime at) throws InvalidRideStatusException {
        require(at, RideStatus.IN_PROGRESS);
        if (ended != null || at.isBefore(legStart))
            throw new InvalidRideStatusException("No moving trip");
        double fraction = (double) Duration.between(legStart, at).toSeconds()
            / Duration.between(legStart, expected).toSeconds();
        return fraction >= 1
            ? drop
            : legOrigin.pointTowards(drop, fraction, "Waypoint " + at.toLocalTime());
    }
    public void changeDestination(Location newDrop, LocalDateTime at, long min)
        throws RideHailingException {
        Location point = position(at);
        if (changed || !at.isBefore(expected) || min < 1)
            throw new InvalidRideStatusException("Destination change unavailable");
        ServiceArea.requireInside(newDrop);
        previousKm += legOrigin.distanceTo(point);
        legOrigin = point;
        legStart = at;
        drop = newDrop;
        changed = true;
        expected = at.plusMinutes(min);
        log(at, status, "Redirected at " + point + " to " + drop);
    }
    public void endEarly(LocalDateTime at) throws InvalidRideStatusException {
        drop = position(at);
        expected = at;
        log(at, status, "Ending at " + drop);
    }
    public void reachDestination(LocalDateTime at) throws InvalidRideStatusException {
        require(at, RideStatus.IN_PROGRESS);
        if (ended != null || at.isBefore(expected))
            throw new InvalidRideStatusException("Drop not due or already reached");
        ended = at;
        captain.finishRide(drop, at);
        customer().arriveAt(drop);
        log(at, status, "Dropped at " + drop);
    }
    public long tripMinutes() {
        return Duration.between(started, ended).toMinutes();
    }
    public long waitMinutes() {
        return Duration.between(arrived, started).toMinutes();
    }
    public double actualDistanceKm() {
        return previousKm + legOrigin.distanceTo(drop);
    }
    public void issueReceipt(FareReceipt bill) throws InvalidRideStatusException {
        if (ended == null || receipt != null || bill == null)
            throw new InvalidRideStatusException("Cannot issue receipt");
        receipt = bill;
    }
    public void requirePayment(LocalDateTime at) throws InvalidRideStatusException {
        require(at, RideStatus.IN_PROGRESS, RideStatus.PAYMENT_PENDING);
        if (receipt == null)
            throw new InvalidRideStatusException("No receipt yet");
    }
    public void complete(PaymentMethod method, LocalDateTime at) throws InvalidRideStatusException {
        requirePayment(at);
        log(at, RideStatus.COMPLETED, "Paid by " + method);
        customer().settle(this);
    }
    public void markPaymentPending(String message, LocalDateTime at)
        throws InvalidRideStatusException {
        requirePayment(at);
        log(at, RideStatus.PAYMENT_PENDING, message);
    }
    public Money cancellationFee(CancellationReason why, LocalDateTime at)
        throws InvalidRideStatusException {
        require(at, RideStatus.REQUESTED, RideStatus.CAPTAIN_ASSIGNED, RideStatus.CAPTAIN_ARRIVED);
        return switch (why) {
            case CUSTOMER_NO_SHOW -> {
                if (arrived == null || at.isBefore(arrived.plusMinutes(5)))
                    throw new InvalidRideStatusException("Wait five minutes at pickup");
                yield request.type().noShowFee();
            }
            case CUSTOMER_CHANGED_PLANS ->
                arrived != null || assigned != null&& at.isAfter(assigned.plusMinutes(2))
                    ? request.type().lateFee()
                    : Money.ZERO;
            case OTP_FAILED -> {
                if (wrong != 3)
                    throw new InvalidRideStatusException("OTP attempts remain");
                yield Money.ZERO;
            }
            case NO_CAPTAIN_AVAILABLE -> {
                require(at, RideStatus.REQUESTED);
                yield Money.ZERO;
            }
        };
    }
    public void cancel(CancellationReason why, Party party, Money charge, LocalDateTime at)
        throws InvalidRideStatusException {
        if (!cancellationFee(why, at).equals(charge) || why.party() != party)
            throw new InvalidRideStatusException("Wrong fee or party");
        reason = why;
        fee = charge;
        if (!fee.isZero())
            customer().addFee(new OutstandingFee(captain, fee, why));
        if (captain != null)
            captain.finishRide(captain.getLocation(), at);
        log(at, RideStatus.CANCELLED, why + " fee " + fee);
    }
    public void rateCaptain(int stars) throws InvalidRideStatusException {
        if (status != RideStatus.COMPLETED || captainRated)
            throw new InvalidRideStatusException("Cannot rate captain");
        captain.receiveRating(stars);
        captainRated = true;
    }
    public void rateCustomer(int stars) throws InvalidRideStatusException {
        if (status != RideStatus.COMPLETED || customerRated)
            throw new InvalidRideStatusException("Cannot rate customer");
        customer().receiveRating(stars);
        customerRated = true;
    }
    public boolean equals(Object o) {
        return o instanceof Ride r && id.equals(r.id);
    }
    public int hashCode() {
        return id.hashCode();
    }
    public String toString() {
        return id + " " + customer() + " / " + captain + " / " + status;
    }
}
