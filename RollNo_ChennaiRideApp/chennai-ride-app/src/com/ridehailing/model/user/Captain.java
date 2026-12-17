package com.ridehailing.model.user;

import com.ridehailing.exception.CaptainBusyException;
import com.ridehailing.exception.CaptainNotEligibleException;
import com.ridehailing.model.common.Location;
import com.ridehailing.model.common.Money;
import com.ridehailing.model.vehicle.Vehicle;
import java.time.LocalDateTime;

public final class Captain extends User {
    private static int next = 2001;
    private final Vehicle vehicle;
    private final double maxPreferredTripKm;
    private CaptainStatus status = CaptainStatus.KYC_PENDING;
    private LocalDateTime freeSince;
    private String currentRide;
    private Money duesOwed;
    private int offersReceived, offersAccepted;
    public Captain(String name, String phone, Location p, Vehicle v) {
        this(name, phone, p, v, 60);
    }
    public Captain(String name, String phone, Location p, Vehicle v, double limit) {
        this(name, phone, p, v, limit, Money.ZERO);
    }
    public Captain(String name, String phone, Location p, Vehicle v, double limit, Money dues,
        int... ratings) {
        super("CAP-" + next++, name, phone, p);
        if (v == null || dues == null || !(limit > 0))
            throw new IllegalArgumentException("Invalid captain");
        vehicle = v;
        maxPreferredTripKm = limit;
        duesOwed = dues;
        for (int stars : ratings) receiveRating(stars);
    }
    public String getRole() {
        return "Captain";
    }
    public Vehicle getVehicle() {
        return vehicle;
    }
    public CaptainStatus status() {
        return status;
    }
    public LocalDateTime freeSince() {
        return freeSince;
    }
    public boolean isFlagged() {
        return getRatingCount() >= 5 && getAverageRating() < 4;
    }
    public double acceptanceRate() {
        return offersReceived == 0 ? 0 : 100.0 * offersAccepted / offersReceived;
    }
    public Money dues() {
        return duesOwed;
    }
    public void addDues(Money amount) {
        duesOwed = duesOwed.plus(amount);
    }
    public Money settleDues() {
        Money paid = duesOwed;
        duesOwed = Money.ZERO;
        return paid;
    }
    public boolean blockedForCash() {
        return duesOwed.isGreaterThan(Money.of(500));
    }
    private void require(CaptainStatus expected) {
        if (status != expected)
            throw new IllegalStateException("Expected " + expected);
    }
    public void verifyKyc() {
        require(CaptainStatus.KYC_PENDING);
        status = CaptainStatus.OFFLINE;
    }
    public void goOnline(Location p, LocalDateTime time) throws CaptainNotEligibleException {
        if (status != CaptainStatus.OFFLINE || freeSince != null && time.isBefore(freeSince))
            throw new CaptainNotEligibleException(
                "Cannot go online at " + time + " from " + status);
        moveTo(p);
        freeSince = time;
        status = CaptainStatus.AVAILABLE;
    }
    public void goOffline() throws CaptainBusyException {
        if (status == CaptainStatus.ON_RIDE)
            throw new CaptainBusyException("Finish current ride first");
        if (status == CaptainStatus.AVAILABLE)
            status = CaptainStatus.OFFLINE;
    }
    public void declineOffer() {
        require(CaptainStatus.AVAILABLE);
        offersReceived++;
    }
    public boolean considers(double km) {
        require(CaptainStatus.AVAILABLE);
        if (km <= maxPreferredTripKm)
            return true;
        offersReceived++;
        return false;
    }
    public void acceptRide(String rideId, LocalDateTime time) throws CaptainBusyException {
        if (!status.canReceiveOffers() || time.isBefore(freeSince))
            throw new CaptainBusyException("Captain unavailable");
        offersReceived++;
        offersAccepted++;
        currentRide = rideId;
        status = CaptainStatus.ON_RIDE;
    }
    public void reachPickup(Location p) {
        require(CaptainStatus.ON_RIDE);
        moveTo(p);
    }
    public void finishRide(Location p, LocalDateTime time) {
        require(CaptainStatus.ON_RIDE);
        moveTo(p);
        freeSince = time;
        currentRide = null;
        status = CaptainStatus.AVAILABLE;
    }
    public String currentRide() {
        return currentRide;
    }
}
