package com.ridehailing.service;

import com.ridehailing.exception.InvalidRideStatusException;
import com.ridehailing.model.ride.Ride;
import com.ridehailing.model.user.Captain;
import java.util.Comparator;
import java.util.List;

public final class RatingService {
    private final CaptainService fleet;
    public RatingService(CaptainService fleet) {
        this.fleet = fleet;
    }
    public void rateCaptain(Ride ride, int stars) throws InvalidRideStatusException {
        ride.rateCaptain(stars);
    }
    public void rateCustomer(Ride ride, int stars) throws InvalidRideStatusException {
        ride.rateCustomer(stars);
    }
    public List<Captain> leaderboard() {
        Comparator<Captain> order = Comparator.comparingDouble(Captain::getAverageRating)
                                        .thenComparingInt(Captain::getRatingCount)
                                        .reversed()
                                        .thenComparing(Captain::getId);
        return fleet.all().stream().sorted(order).toList();
    }
    public List<Captain> flaggedCaptains() {
        return leaderboard().stream().filter(Captain::isFlagged).toList();
    }
}
