package com.ridehailing.service;

import com.ridehailing.exception.InvalidRideStatusException;
import com.ridehailing.exception.NoCaptainAvailableException;
import com.ridehailing.exception.RideHailingException;
import com.ridehailing.model.common.Location;
import com.ridehailing.model.common.Money;
import com.ridehailing.model.ride.CancellationReason;
import com.ridehailing.model.ride.CancellationReason.Party;
import com.ridehailing.model.ride.Ride;
import com.ridehailing.model.ride.RideStatus;
import com.ridehailing.model.user.Captain;
import com.ridehailing.time.SimulatedClock;
import java.util.Comparator;
import java.util.Locale;

public final class MatchingService {
    private final SimulatedClock clock;
    private final CaptainService fleet;
    private final FareService fares;
    public MatchingService(SimulatedClock clock, CaptainService fleet, FareService fares) {
        this.clock = clock;
        this.fleet = fleet;
        this.fares = fares;
    }
    public String ineligibilityReason(Captain c, Ride r) {
        if (!c.status().canReceiveOffers())
            return c.status().name().toLowerCase(Locale.ROOT);
        if (c.freeSince().isAfter(clock.now()))
            return "not free yet";
        if (c.getVehicle().getType() != r.request().type())
            return "wrong vehicle";
        double km = c.getLocation().distanceTo(r.request().pickup());
        if (km > 7.5)
            return String.format(Locale.US, "too far (%.1f km at %s)", km, c.getLocation());
        if (r.request().method().isCash() && c.blockedForCash())
            return "blocked for cash rides (owes " + c.dues() + ")";
        if (r.excluded(c))
            return "previously declined or withdrew";
        return null;
    }
    public void dispatch(Ride ride) throws RideHailingException {
        dispatch(ride, null);
    }
    public void dispatch(Ride ride, java.util.function.Predicate<Captain> manual)
        throws RideHailingException {
        if (ride.status() != RideStatus.REQUESTED)
            throw new InvalidRideStatusException("Not searching");
        Location pickup = ride.request().pickup();
        Comparator<Captain> nearest =
            Comparator.comparingDouble((Captain c) -> c.getLocation().distanceTo(pickup))
                .thenComparing(Captain::getId);

        for (Captain c : fleet.all()
                 .stream()
                 .filter(c -> ineligibilityReason(c, ride) == null)
                 .sorted(nearest)
                 .toList()) {
            if (!c.considers(pickup.distanceTo(ride.drop()))) {
                ride.reject(c);
            } else if (manual != null && !manual.test(c)) {
                c.declineOffer();
                ride.decline(c, "manual");
            }
            if (ride.excluded(c)) {
                if (ride.rejections() >= 3)
                    break;
                continue;
            }
            long minutes = fares.minutes(c.getVehicle(), c.getLocation(), pickup, clock.now());
            ride.assignCaptain(c, clock.now(), clock.now().plusMinutes(minutes));
            return;
        }
        ride.cancel(CancellationReason.NO_CAPTAIN_AVAILABLE, Party.SYSTEM, Money.ZERO, clock.now());
        throw new NoCaptainAvailableException("No captain available for " + ride.getId());
    }
}
