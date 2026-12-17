package com.ridehailing.app;

import static com.ridehailing.model.common.ChennaiPlaces.*;

import com.ridehailing.check.ConsoleMenu;
import com.ridehailing.exception.InvalidOtpException;
import com.ridehailing.exception.PaymentPendingException;
import com.ridehailing.exception.RideHailingException;
import com.ridehailing.model.common.Location;
import com.ridehailing.model.common.Money;
import com.ridehailing.model.payment.PaymentMethod;
import com.ridehailing.model.ride.CancellationReason;
import com.ridehailing.model.ride.CancellationReason.Party;
import com.ridehailing.model.ride.Ride;
import com.ridehailing.model.ride.RideStatus;
import com.ridehailing.model.user.Captain;
import com.ridehailing.model.user.Customer;
import com.ridehailing.model.vehicle.Auto;
import com.ridehailing.model.vehicle.Cab;
import com.ridehailing.model.vehicle.VehicleType;
import com.ridehailing.service.EarningsService;
import com.ridehailing.service.RideService;
import com.ridehailing.time.SimulatedClock;
import java.util.Locale;

public final class ChennaiRideApp {
    private final ChennaiWorld world;
    private final RideService rides;
    private final SimulatedClock clock;
    public ChennaiRideApp(ChennaiWorld w) {
        world = w;
        rides = w.rides();
        clock = w.clock();
    }
    public static void main(String[] args) {
        try {
            if (args.length > 0 && args[0].equals("menu")) {
                new ConsoleMenu(new ChennaiWorld()).run();
                return;
            }
            new ChennaiRideApp(new ChennaiWorld()).run();
        } catch (RideHailingException | RuntimeException e) {
            System.err.println("Simulation stopped: " + e.getMessage());
            System.exit(1);
        }
    }
    private void section(String title) {
        System.out.println("\n" + clock.now().toLocalTime() + "  " + title);
    }
    private Ride assign(Customer c, Location d, VehicleType type, PaymentMethod method,
        String coupon) throws RideHailingException {
        Ride r = rides.bookRide(c, c.getLocation(), d, type, 1, method, coupon);
        rides.dispatch(r);
        System.out.println(
            r.getId() + " " + c + " | " + r.request().pickup() + " to " + d + " | " + r.offers());
        return r;
    }
    private void pickup(Ride r) throws RideHailingException {
        clock.until(r.eta());
        rides.arrive(r);
    }
    private void start(Ride r) throws RideHailingException {
        rides.start(r, r.revealOtpTo(r.customer()));
    }
    private void finish(Ride r) throws RideHailingException {
        clock.until(r.expected());
        System.out.println(rides.finish(r));
        System.out.println(r.receipt());
    }
    private void wrong(Ride r) throws RideHailingException {
        try {
            rides.start(r, 0);
        } catch (InvalidOtpException e) {
            System.out.println(e.getMessage());
        }
    }
    public void run() throws RideHailingException {
        Customer a = world.customer(0), b = world.customer(1), c = world.customer(2),
                 d = world.customer(3);
        section("CHENNAI RIDE APP | 4 customers, " + world.fleet().all().size() + " captains");
        clock.advance(40);
        section("01  Egmore to Tambaram | estimates");
        for (VehicleType t : VehicleType.values())
            System.out.println(t + " | " + rides.estimate(a, EGMORE, TAMBARAM, t, null));
        section("02  Cab Economy / Wallet");
        Ride r = assign(a, TAMBARAM, VehicleType.CAB_ECONOMY, PaymentMethod.WALLET, null);
        pickup(r);
        start(r);
        finish(r);
        System.out.println(r.timelineAsText());
        System.out.println("Wallet remaining " + a.getWalletBalance());
        section("03  Nearest Auto declines a long trip");
        r = assign(b, CHENNAI_AIRPORT, VehicleType.AUTO, PaymentMethod.UPI, null);
        pickup(r);
        start(r);
        finish(r);
        section("04  Cancel after four minutes and carry fee to next ride");
        r = assign(c, CHENNAI_CENTRAL, VehicleType.BIKE, PaymentMethod.CASH, null);
        clock.advance(4);
        rides.cancel(r, CancellationReason.CUSTOMER_CHANGED_PLANS, Party.CUSTOMER);
        System.out.println(r.timelineAsText());
        r = assign(c, CHENNAI_CENTRAL, VehicleType.BIKE, PaymentMethod.CASH, null);
        pickup(r);
        start(r);
        finish(r);
        section("05  Five-minute no-show and recovery");
        r = assign(a, CHROMEPET, VehicleType.CAB_ECONOMY, PaymentMethod.CASH, null);
        pickup(r);
        clock.advance(5);
        rides.cancel(r, CancellationReason.CUSTOMER_NO_SHOW, Party.CAPTAIN);
        System.out.println(r.timelineAsText());
        r = assign(a, CHROMEPET, VehicleType.CAB_ECONOMY, PaymentMethod.WALLET, null);
        pickup(r);
        start(r);
        finish(r);
        section("06  OTP recovery and automatic cancellation");
        r = assign(c, EGMORE, VehicleType.BIKE, PaymentMethod.UPI, null);
        pickup(r);
        wrong(r);
        wrong(r);
        start(r);
        finish(r);
        r = assign(c, CHENNAI_CENTRAL, VehicleType.BIKE, PaymentMethod.CASH, null);
        pickup(r);
        wrong(r);
        wrong(r);
        wrong(r);
        System.out.println(r.timelineAsText());
        section("07  Redirect, then end a separate ride early");
        r = assign(b, TAMBARAM, VehicleType.AUTO, PaymentMethod.UPI, null);
        pickup(r);
        start(r);
        clock.advance(5);
        rides.changeDestination(r, CHROMEPET);
        finish(r);
        System.out.println(r.timelineAsText());
        r = assign(b, TAMBARAM, VehicleType.AUTO, PaymentMethod.CASH, null);
        pickup(r);
        start(r);
        clock.advance(4);
        System.out.println(rides.endEarly(r));
        System.out.println(r.timelineAsText());
        System.out.println(r.receipt());
        clock.until(clock.now().toLocalDate().atTime(18, 0));
        section("08  Bank outage, booking block and cash retry");
        r = assign(d, EGMORE, VehicleType.CAB_PREMIUM, PaymentMethod.UPI, null);
        pickup(r);
        start(r);
        finish(r);
        System.out.println(r);
        try {
            rides.bookRide(d, EGMORE, CHENNAI_CENTRAL, VehicleType.CAB_PREMIUM, 1);
        } catch (PaymentPendingException e) {
            System.out.println("Booking refused: " + e.getMessage());
        }
        Captain first = r.captain();
        Money old = first.dues();
        System.out.println(rides.pay(r, PaymentMethod.CASH));
        System.out.println(r.timelineAsText());
        section("09  Cash dues threshold");
        r = rides.bookRide(d, EGMORE, CHENNAI_CENTRAL, VehicleType.CAB_PREMIUM, 1);
        System.out.println(first + " previously owed " + old + ", now "
            + world.matching().ineligibilityReason(first, r));
        rides.dispatch(r);
        System.out.println(r.offers());
        pickup(r);
        start(r);
        finish(r);
        clock.until(clock.now().toLocalDate().atTime(23, 30));
        section("10  Night ride / FIRSTRIDE");
        r = assign(a, CHENNAI_AIRPORT, VehicleType.CAB_ECONOMY, PaymentMethod.WALLET, "FIRSTRIDE");
        pickup(r);
        start(r);
        finish(r);
        section("11  Two-way ratings and leaderboard");
        for (Ride trip : rides.all())
            if (trip.status() == RideStatus.COMPLETED) {
                int stars = trip.request().method() == PaymentMethod.CASH ? 4 : 5;
                world.ratings().rateCaptain(trip, stars);
                world.ratings().rateCustomer(trip, 5);
                System.out.println(trip.getId() + " captain " + stars + " / customer 5");
            }
        for (Captain driver : world.ratings().leaderboard())
            System.out.printf(Locale.US, "%s | %.2f (%d ratings) | accepted %.1f%%%n", driver,
                driver.getAverageRating(), driver.getRatingCount(), driver.acceptanceRate());
        System.out.println("Flagged: " + world.ratings().flaggedCaptains());
        section("12  End-of-day report");
        EarningsService.DayEarnings day = world.earnings().day(clock.now().toLocalDate());
        for (Captain driver : world.fleet().all())
            System.out.println(
                driver + " earned " + day.earned(driver) + " | dues " + driver.dues());
        System.out.println(day);
        System.out.println("Books balanced: " + (world.earnings().isBalanced() ? "YES" : "NO"));
    }
}
