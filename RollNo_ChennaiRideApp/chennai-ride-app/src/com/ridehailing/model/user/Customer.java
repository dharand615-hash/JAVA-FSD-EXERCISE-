package com.ridehailing.model.user;

import com.ridehailing.exception.InsufficientWalletBalanceException;
import com.ridehailing.model.common.Location;
import com.ridehailing.model.common.Money;
import com.ridehailing.model.ride.OutstandingFee;
import com.ridehailing.model.ride.Ride;
import com.ridehailing.model.ride.RideStatus;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class Customer extends User {
    private static int next = 1001;
    private final String upiId;
    private Money walletBalance = Money.ZERO;
    private final List<Ride> rideHistory = new ArrayList<>();
    private final List<OutstandingFee> outstandingFees = new ArrayList<>();
    private final Set<String> usedCoupons = new HashSet<>();
    public Customer(String name, String phone, Location p, String upi) {
        super("CUS-" + next++, name, phone, p);
        if (upi == null || !upi.matches("[^@ ]+@[^@ ]+"))
            throw new IllegalArgumentException("Invalid UPI ID");
        upiId = upi;
    }
    public String getRole() {
        return "Customer";
    }
    public String getUpiId() {
        return upiId;
    }
    public Money getWalletBalance() {
        return walletBalance;
    }
    public void topUpWallet(Money amount) {
        if (amount.isZero() || amount.isGreaterThan(Money.of(10000)))
            throw new IllegalArgumentException("Top up above zero and at most ₹10,000");
        walletBalance = walletBalance.plus(amount);
    }
    public void debitWallet(Money amount) throws InsufficientWalletBalanceException {
        if (walletBalance.isLessThan(amount))
            throw new InsufficientWalletBalanceException(walletBalance, amount);
        walletBalance = walletBalance.minus(amount);
    }
    public List<Ride> getRideHistory() {
        return List.copyOf(rideHistory);
    }
    public void recordRide(Ride ride) {
        if (!equals(ride.customer()) || rideHistory.contains(ride))
            throw new IllegalArgumentException("Invalid history entry");
        rideHistory.add(ride);
    }
    public List<OutstandingFee> fees() {
        return List.copyOf(outstandingFees);
    }
    public void addFee(OutstandingFee fee) {
        outstandingFees.add(fee);
    }
    public boolean hasUsed(String code) {
        return usedCoupons.contains(code);
    }
    public void settle(Ride r) {
        if (!equals(r.customer()) || r.status() != RideStatus.COMPLETED)
            throw new IllegalStateException("Unpaid ride");
        outstandingFees.removeAll(r.receipt().fees());
        if (!r.receipt().coupon().isZero())
            usedCoupons.add(r.request().coupon());
    }
    public void arriveAt(Location p) {
        moveTo(p);
    }
}
