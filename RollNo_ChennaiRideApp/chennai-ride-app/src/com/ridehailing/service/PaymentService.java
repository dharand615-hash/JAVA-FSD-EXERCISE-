package com.ridehailing.service;

import com.ridehailing.exception.InsufficientWalletBalanceException;
import com.ridehailing.exception.RideHailingException;
import com.ridehailing.model.payment.CashPayment;
import com.ridehailing.model.payment.Payable;
import com.ridehailing.model.payment.PaymentMethod;
import com.ridehailing.model.payment.PaymentStatus;
import com.ridehailing.model.payment.UpiPayment;
import com.ridehailing.model.payment.WalletPayment;
import com.ridehailing.model.ride.Ride;
import com.ridehailing.time.SimulatedClock;
import java.util.Random;

public final class PaymentService {
    private final EarningsService earnings;
    private final SimulatedClock clock;
    private final Random random;
    public PaymentService(EarningsService earnings, SimulatedClock clock, Random random) {
        this.earnings = earnings;
        this.clock = clock;
        this.random = random;
    }
    public String collect(Ride ride, PaymentMethod method) throws RideHailingException {
        ride.requirePayment(clock.now());
        Payable payable = switch (method) {
            case CASH -> new CashPayment();
            case UPI -> new UpiPayment(ride.customer(), clock.now(), random);
            case WALLET -> new WalletPayment(ride.customer());
        };
        PaymentStatus result;
        try {
            result = payable.pay(ride.receipt().total());
        } catch (InsufficientWalletBalanceException e) {
            result = PaymentStatus.FAILED;
        }
        if (result == PaymentStatus.SUCCESS) {
            ride.complete(payable.method(), clock.now());
            earnings.record(
                clock.now().toLocalDate(), ride.captain(), ride.receipt(), payable.method());
        } else
            ride.markPaymentPending(payable.resultMessage(), clock.now());
        return payable.resultMessage();
    }
}
