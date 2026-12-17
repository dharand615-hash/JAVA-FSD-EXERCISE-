package com.ridehailing.check;

import static com.ridehailing.model.common.ChennaiPlaces.*;

import com.ridehailing.app.ChennaiWorld;
import com.ridehailing.exception.ActiveRideExistsException;
import com.ridehailing.exception.CaptainBusyException;
import com.ridehailing.exception.InsufficientWalletBalanceException;
import com.ridehailing.exception.InvalidBookingException;
import com.ridehailing.exception.InvalidOtpException;
import com.ridehailing.exception.InvalidRideStatusException;
import com.ridehailing.exception.NoCaptainAvailableException;
import com.ridehailing.exception.OutOfServiceAreaException;
import com.ridehailing.exception.PaymentPendingException;
import com.ridehailing.model.common.Location;
import com.ridehailing.model.common.Money;
import com.ridehailing.model.payment.PaymentMethod;
import com.ridehailing.model.payment.PaymentStatus;
import com.ridehailing.model.payment.UpiPayment;
import com.ridehailing.model.payment.WalletPayment;
import com.ridehailing.model.ride.CancellationReason;
import com.ridehailing.model.ride.CancellationReason.Party;
import com.ridehailing.model.ride.FareReceipt;
import com.ridehailing.model.ride.OutstandingFee;
import com.ridehailing.model.ride.Ride;
import com.ridehailing.model.ride.RideStatus;
import com.ridehailing.model.user.Captain;
import com.ridehailing.model.user.Customer;
import com.ridehailing.model.vehicle.Auto;
import com.ridehailing.model.vehicle.Bike;
import com.ridehailing.model.vehicle.Vehicle;
import com.ridehailing.model.vehicle.VehicleType;
import com.ridehailing.notification.RideEvent;
import com.ridehailing.notification.SmsNotifier;
import com.ridehailing.service.EarningsService;
import com.ridehailing.service.FareService;
import com.ridehailing.service.RideService;
import com.ridehailing.time.SimulatedClock;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;

public final class SelfCheck {
    private static int passed, total;
    private interface Action {
        void run() throws Exception;
    }
    private static void check(String name, boolean condition) {
        total++;
        if (condition)
            passed++;
        System.out.println((condition ? "PASS  " : "FAIL  ") + name);
    }
    private static void expect(String name, Class<? extends Exception> type, Action action) {
        try {
            action.run();
            check(name, false);
        } catch (Exception e) {
            check(name + " (" + e.getClass().getSimpleName() + ")", type.isInstance(e));
        }
    }
    public static void main(String[] args) {
        try {
            valuesAndFares();
            lifecycle();
            matchingAndFees();
        } catch (Exception e) {
            check("Unexpected error: " + e, false);
        }
        System.out.println(passed + " / " + total + " passed, " + (total - passed) + " failed");
        if (passed != total)
            System.exit(1);
    }
    private static void valuesAndFares() throws Exception {
        check("HALF_UP", Money.of("10.005").equals(Money.of("10.01")));
        expect("No negative balance", IllegalArgumentException.class,
            () -> Money.of(10).minus(Money.of(20)));
        check("Equal amounts", Money.of(20).equals(Money.of("20.00")));
        check("Haversine distance",
            EGMORE.distanceTo(TAMBARAM) > 23.9 && EGMORE.distanceTo(TAMBARAM) < 24.1);
        check("Coordinates define equality",
            EGMORE.equals(new Location("Station", 13.0732, 80.2609)));
        expect("TN plates only", IllegalArgumentException.class,
            () -> new Bike("KA-01-AB-1234", "Splendor"));
        Vehicle bike = VehicleType.BIKE.rateCard();
        check("Bike minimum", bike.calculateBaseFare(1, 3).equals(Money.of(25)));
        check("Congested peak", bike.travelMinutes(10, true, true) == 36);
        ChennaiWorld w = new ChennaiWorld();
        FareService fares = new FareService();
        LocalDateTime now = w.clock().now();
        Captain driver = w.fleet().all().get(3), previous = w.fleet().all().get(0);
        FareReceipt one = fares.receipt(
            VehicleType.CAB_ECONOMY.rateCard(), 10, 25, 0, BigDecimal.ONE, now, null, List.of());
        check("Example 1 total " + one.total(), one.total().equals(Money.of("238.88")));
        FareReceipt two = fares.receipt(VehicleType.AUTO.rateCard(), 8, 20, 6,
            new BigDecimal("1.2"), now.withHour(23), "FIRSTRIDE",
            List.of(
                new OutstandingFee(previous, Money.of(25), CancellationReason.CUSTOMER_NO_SHOW)));
        check("Example 2 total " + two.total(),
            two.total().equals(Money.of(178)) && two.night().equals(Money.of("31.92"))
                && two.gst().equals(Money.of("8.48")));
        EarningsService ledger = w.earnings();
        ledger.record(now.toLocalDate(), driver, two, PaymentMethod.CASH);
        EarningsService.DayEarnings day = ledger.day(now.toLocalDate());
        check(
            "Example 3 driver " + day.earned(driver) + " and prior captain " + day.earned(previous),
            day.earned(driver).equals(Money.of("115.62"))
                && day.earned(previous).equals(Money.of(20)));
        check("Example 3 cash dues " + driver.dues(),
            driver.dues().equals(Money.of("62.38")) && ledger.isBalanced());
        check("Peak hotspot demand",
            fares.surge(CHENNAI_CENTRAL, now, 4, 2).equals(new BigDecimal("1.8")));
        check("Zero supply",
            fares.surge(EGMORE, now.withHour(15), 0, 0).equals(new BigDecimal("1.5")));
        check("Surge cap", fares.surge(EGMORE, now, 20, 1).equals(new BigDecimal("2.0")));
        Customer c = w.customer(1);
        c.topUpWallet(Money.of(50));
        WalletPayment wallet = new WalletPayment(c);
        expect(
            "Low wallet", InsufficientWalletBalanceException.class, () -> wallet.pay(one.total()));
        check("Debit atomic", c.getWalletBalance().equals(Money.of(50)));
        expect("Payment is single-use", IllegalStateException.class, () -> wallet.pay(Money.of(1)));
        check("SMS skips start", !new SmsNotifier(w.log()).handles(RideEvent.RIDE_STARTED));
        check("UPI outage",
            new UpiPayment(w.customer(3), now.withHour(18), new Random(1)).pay(one.total())
                == PaymentStatus.FAILED);
    }
    private static void lifecycle() throws Exception {
        ChennaiWorld w = new ChennaiWorld();
        Customer a = w.customer(0);
        RideService s = w.rides();
        SimulatedClock clock = w.clock();
        VehicleType bike = VehicleType.BIKE;
        expect("Auto capacity", InvalidBookingException.class,
            () -> s.bookRide(a, EGMORE, TAMBARAM, VehicleType.AUTO, 4));
        expect("Outside city", OutOfServiceAreaException.class,
            () -> s.bookRide(a, EGMORE, new Location("Outside", 12, 80), bike, 1));
        expect("Too short", InvalidBookingException.class,
            () -> s.bookRide(a, EGMORE, EGMORE, bike, 1));
        expect("Far pickup", InvalidBookingException.class,
            () -> s.bookRide(a, T_NAGAR, TAMBARAM, bike, 1));
        expect("Unknown coupon", InvalidBookingException.class,
            () -> s.bookRide(a, EGMORE, TAMBARAM, bike, 1, PaymentMethod.CASH, "UNKNOWN"));
        Ride r = s.bookRide(a, EGMORE, TAMBARAM, bike, 1);
        expect("Active ride", ActiveRideExistsException.class,
            () -> s.bookRide(a, EGMORE, TAMBARAM, bike, 1));
        expect("Private OTP", IllegalArgumentException.class, () -> r.revealOtpTo(w.customer(1)));
        expect("Immutable history", UnsupportedOperationException.class,
            () -> a.getRideHistory().add(r));
        check("Cash block at ₹540",
            w.matching().ineligibilityReason(w.fleet().all().get(1), r).contains("blocked"));
        s.dispatch(r);
        expect("Busy captain", CaptainBusyException.class, () -> r.captain().goOffline());
        expect("Start before pickup", InvalidRideStatusException.class,
            () -> r.start(0, clock.now(), 3));
        expect("Early arrival", InvalidRideStatusException.class, () -> s.arrive(r));
        clock.advance(2);
        s.cancel(r, CancellationReason.CUSTOMER_CHANGED_PLANS, Party.CUSTOMER);
        check("Two minutes free", r.fee().isZero());
        expect("Cancelled rating", InvalidRideStatusException.class,
            () -> w.ratings().rateCaptain(r, 5));
        Ride otp = s.bookRide(a, EGMORE, TAMBARAM, bike, 1);
        s.dispatch(otp);
        clock.until(otp.eta());
        s.arrive(otp);
        for (int i = 1; i <= 3; i++)
            expect("Bad OTP " + i, InvalidOtpException.class, () -> s.start(otp, 0));
        check("OTP cancellation",
            otp.status() == RideStatus.CANCELLED && otp.reason() == CancellationReason.OTP_FAILED
                && otp.fee().isZero());
        Ride trip = s.bookRide(a, EGMORE, TAMBARAM, bike, 1, PaymentMethod.WALLET);
        s.dispatch(trip);
        clock.until(trip.eta());
        s.arrive(trip);
        s.start(trip, trip.revealOtpTo(a));
        expect("No cancellation in progress", InvalidRideStatusException.class,
            () -> s.cancel(trip, CancellationReason.CUSTOMER_CHANGED_PLANS, Party.CUSTOMER));
        expect("No early drop", InvalidRideStatusException.class, () -> s.finish(trip));
        clock.advance(4);
        Location point = trip.position(clock.now());
        s.changeDestination(trip, T_NAGAR);
        expect("Only one change", InvalidRideStatusException.class,
            () -> s.changeDestination(trip, CHROMEPET));
        clock.until(trip.expected());
        s.finish(trip);
        check("Two legs",
            Math.abs(trip.actualDistanceKm() - EGMORE.distanceTo(point) - point.distanceTo(T_NAGAR))
                < 0.00001);
        expect("No double payment", InvalidRideStatusException.class,
            () -> s.pay(trip, PaymentMethod.CASH));
        w.ratings().rateCaptain(trip, 5);
        expect("One rating per side", InvalidRideStatusException.class,
            () -> w.ratings().rateCaptain(trip, 3));
        check("WhatsApp extension",
            w.log().forUser(a).stream().anyMatch(x -> x.startsWith("WhatsApp RIDE_COMPLETED")));
        check("Digital ledger balanced", w.earnings().isBalanced());
    }
    private static void matchingAndFees() throws Exception {
        ChennaiWorld w = new ChennaiWorld();
        RideService s = w.rides();
        Customer c = w.customer(1);
        SimulatedClock clock = w.clock();
        Ride noShow = s.bookRide(c, EGMORE, CHENNAI_CENTRAL, VehicleType.AUTO, 1);
        s.dispatch(noShow);
        clock.until(noShow.eta());
        s.arrive(noShow);
        expect("No early no-show", InvalidRideStatusException.class,
            () -> s.cancel(noShow, CancellationReason.CUSTOMER_NO_SHOW, Party.CAPTAIN));
        clock.advance(5);
        s.cancel(noShow, CancellationReason.CUSTOMER_NO_SHOW, Party.CAPTAIN);
        check("No-show fee carried", c.fees().size() == 1 && noShow.fee().equals(Money.of(30)));
        Ride retry = s.bookRide(
            c, EGMORE, TAMBARAM, VehicleType.CAB_ECONOMY, 1, PaymentMethod.WALLET, "FIRSTRIDE");
        s.dispatch(retry);
        clock.until(retry.eta());
        s.arrive(retry);
        s.start(retry, retry.revealOtpTo(c));
        clock.until(retry.expected());
        s.finish(retry);
        check("Failed payment retains fee",
            retry.status() == RideStatus.PAYMENT_PENDING && c.fees().size() == 1);
        expect("Pending payment blocks booking", PaymentPendingException.class,
            () -> s.bookRide(c, TAMBARAM, EGMORE, VehicleType.BIKE, 1));
        s.pay(retry, PaymentMethod.CASH);
        check("Retry settles previous captain",
            c.fees().isEmpty()
                && w.earnings()
                    .day(clock.now().toLocalDate())
                    .earned(noShow.captain())
                    .equals(Money.of(24)));
        expect("Coupon spent", InvalidBookingException.class,
            ()
                -> s.bookRide(
                    c, TAMBARAM, EGMORE, VehicleType.BIKE, 1, PaymentMethod.CASH, "FIRSTRIDE"));
        Ride empty = s.bookRide(c, TAMBARAM, EGMORE, VehicleType.BIKE, 1);
        expect("No eligible captain", NoCaptainAvailableException.class, () -> s.dispatch(empty));
        check("No match cancelled", empty.reason() == CancellationReason.NO_CAPTAIN_AVAILABLE);
        Ride rematch = s.bookRide(w.customer(0), EGMORE, CHENNAI_CENTRAL, VehicleType.AUTO, 1);
        s.dispatch(rematch);
        Captain original = rematch.captain();
        s.captainCancels(rematch);
        check("Withdrawn driver excluded",
            rematch.excluded(original) && !original.equals(rematch.captain()));
        clock.until(rematch.eta());
        s.arrive(rematch);
        s.start(rematch, rematch.revealOtpTo(rematch.customer()));
        clock.advance(1);
        s.endEarly(rematch);
        check("Early drop bills partial route",
            rematch.actualDistanceKm() > 0
                && rematch.actualDistanceKm() < EGMORE.distanceTo(CHENNAI_CENTRAL));
        check("End of day balanced", w.earnings().isBalanced());
        ChennaiWorld manual = new ChennaiWorld();
        for (int i = 0; i < 3; i++) {
            Captain extra = new Captain(
                "Extra " + i, "+91 98765 9000" + i, EGMORE, new Bike("TN-02-Z-900" + i, "Demo"));
            extra.verifyKyc();
            extra.goOnline(EGMORE, manual.clock().now());
            manual.fleet().register(extra);
        }
        Ride test =
            manual.rides().bookRide(manual.customer(0), EGMORE, TAMBARAM, VehicleType.BIKE, 1);
        expect("Manual dispatch stops at three declines", NoCaptainAvailableException.class,
            () -> manual.rides().dispatch(test, driver -> false));
        check("Three rejections", test.rejections() == 3 && test.status() == RideStatus.CANCELLED);
    }
}
