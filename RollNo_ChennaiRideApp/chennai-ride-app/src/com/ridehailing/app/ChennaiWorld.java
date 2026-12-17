package com.ridehailing.app;

import static com.ridehailing.model.common.ChennaiPlaces.*;

import com.ridehailing.exception.RideHailingException;
import com.ridehailing.model.common.Money;
import com.ridehailing.model.user.Captain;
import com.ridehailing.model.user.Customer;
import com.ridehailing.model.vehicle.Auto;
import com.ridehailing.model.vehicle.Bike;
import com.ridehailing.model.vehicle.CabEconomy;
import com.ridehailing.model.vehicle.CabPremium;
import com.ridehailing.notification.NotificationLog;
import com.ridehailing.notification.PushNotifier;
import com.ridehailing.notification.SmsNotifier;
import com.ridehailing.notification.WhatsAppNotifier;
import com.ridehailing.service.CaptainService;
import com.ridehailing.service.CustomerService;
import com.ridehailing.service.EarningsService;
import com.ridehailing.service.FareService;
import com.ridehailing.service.MatchingService;
import com.ridehailing.service.PaymentService;
import com.ridehailing.service.RatingService;
import com.ridehailing.service.RideService;
import com.ridehailing.time.SimulatedClock;
import java.util.List;
import java.util.Random;

public final class ChennaiWorld {
    private final SimulatedClock clock = new SimulatedClock();
    private final CaptainService fleet = new CaptainService();
    private final CustomerService customers = new CustomerService();
    private final FareService fares = new FareService();
    private final MatchingService matching = new MatchingService(clock, fleet, fares);
    private final EarningsService earnings = new EarningsService();
    private final PaymentService payments = new PaymentService(earnings, clock, new Random(42));
    private final NotificationLog log = new NotificationLog();
    private final RideService rides = new RideService(clock, fleet, matching, fares, payments,
        List.of(new PushNotifier(log), new SmsNotifier(log), new WhatsAppNotifier(log)),
        new Random(73));
    private final RatingService ratings = new RatingService(fleet);
    public SimulatedClock clock() {
        return clock;
    }
    public CaptainService fleet() {
        return fleet;
    }
    public Customer customer(int i) {
        return customers.all().get(i);
    }
    public RideService rides() {
        return rides;
    }
    public RatingService ratings() {
        return ratings;
    }
    public MatchingService matching() {
        return matching;
    }
    public EarningsService earnings() {
        return earnings;
    }
    public NotificationLog log() {
        return log;
    }
    public ChennaiWorld() throws RideHailingException {
        customers.register(new Customer("Arun", "+91 98401 10001", EGMORE, "arun@upi"));
        customers.register(new Customer("Divya", "+91 98401 10002", EGMORE, "divya@upi"));
        customers.register(new Customer("Kavin", "+91 98401 10003", EGMORE, "kavin@upi"));
        customers.register(
            new Customer("Meena", "+91 98401 10004", CHENNAI_CENTRAL, "meena@okbank"));
        customer(0).topUpWallet(Money.of(2000));
        fleet.register(
            new Captain("Ravi", "+91 98402 20001", EGMORE, new Bike("TN-09-A-1001", "Splendor")));
        fleet.register(new Captain("Mani", "+91 98402 20002", CHENNAI_CENTRAL,
            new Bike("TN-09-A-1002", "Pulsar"), 60, Money.of(540)));
        fleet.register(new Captain("Selvi", "+91 98402 20003", EGMORE,
            new Auto("TN-09-B-1003", "Bajaj"), 4, Money.ZERO, 3, 3, 4, 3, 4));
        fleet.register(new Captain(
            "Bala", "+91 98402 20004", CHENNAI_CENTRAL, new Auto("TN-09-B-1004", "Piaggio")));
        fleet.register(new Captain(
            "Priya", "+91 98402 20005", EGMORE, new CabEconomy("TN-09-C-1005", "Dzire")));
        fleet.register(new Captain(
            "Kumar", "+91 98402 20006", CHROMEPET, new CabEconomy("TN-09-C-1006", "Etios")));
        fleet.register(new Captain("Vijay", "+91 98402 20007", CHENNAI_CENTRAL,
            new CabPremium("TN-09-D-1007", "Innova"), 60, Money.of(495)));
        fleet.register(new Captain(
            "Nila", "+91 98402 20008", T_NAGAR, new CabPremium("TN-09-D-1008", "Carens")));
        for (Captain c : fleet.all()) {
            c.verifyKyc();
            c.goOnline(c.getLocation(), clock.now());
        }
        fleet.register(
            new Captain("Devi", "+91 98402 20009", KOYAMBEDU, new Bike("TN-09-E-1009", "Shine")));
    }
}
