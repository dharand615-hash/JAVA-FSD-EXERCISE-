package com.ridehailing.check;

import static com.ridehailing.model.common.ChennaiPlaces.*;

import com.ridehailing.app.ChennaiWorld;
import com.ridehailing.exception.RideHailingException;
import com.ridehailing.model.common.Location;
import com.ridehailing.model.common.Money;
import com.ridehailing.model.payment.PaymentMethod;
import com.ridehailing.model.ride.CancellationReason;
import com.ridehailing.model.ride.CancellationReason.Party;
import com.ridehailing.model.ride.Ride;
import com.ridehailing.model.user.Captain;
import com.ridehailing.model.user.Customer;
import com.ridehailing.model.vehicle.Auto;
import com.ridehailing.model.vehicle.VehicleType;
import com.ridehailing.service.EarningsService;
import com.ridehailing.service.RideService;
import com.ridehailing.time.SimulatedClock;
import java.time.LocalDateTime;
import java.util.List;

public final class ConsoleMenu {
    private final ChennaiWorld world;
    private final RideService rides;
    private final SimulatedClock clock;
    private final java.util.Scanner input = new java.util.Scanner(System.in);
    private final List<Location> places = List.of(EGMORE, CHENNAI_CENTRAL, T_NAGAR, KOYAMBEDU,
        CHENNAI_AIRPORT, TAMBARAM, CHROMEPET, PERUNGUDI, SHOLINGANALLUR);
    private Customer customer;
    private Ride current;
    public ConsoleMenu(ChennaiWorld world) {
        this.world = world;
        rides = world.rides();
        clock = world.clock();
        customer = world.customer(0);
    }
    private String ask(String prompt) {
        System.out.print(prompt + " > ");
        if (!input.hasNextLine())
            throw new java.util.NoSuchElementException();
        return input.nextLine().trim();
    }
    private int number(String prompt) {
        return Integer.parseInt(ask(prompt));
    }
    private <T> T choose(List<T> choices) {
        for (int i = 0; i < choices.size(); i++) System.out.println((i + 1) + " " + choices.get(i));
        int index = number("Choose") - 1;
        if (index < 0 || index >= choices.size())
            throw new IllegalArgumentException("Select a listed number");
        return choices.get(index);
    }
    private Ride trip() {
        if (current == null)
            throw new IllegalStateException("Book a ride first");
        return current;
    }
    private void book() throws RideHailingException {
        Location p = customer.getLocation(), d = choose(places);
        for (VehicleType t : VehicleType.values())
            System.out.println(t + " " + rides.estimate(customer, p, d, t, null));
        VehicleType t = choose(List.of(VehicleType.values()));
        int n = number("Passengers");
        PaymentMethod method = choose(List.of(PaymentMethod.values()));
        String coupon = ask("Coupon or Enter");
        current = rides.bookRide(customer, p, d, t, n, method, coupon.isEmpty() ? null : coupon);
        System.out.println(current.estimate());
    }
    private void customerMenu() throws RideHailingException {
        switch (
            number("1 Switch user | 2 Book | 3 Show OTP | 4 Cancel | 5 Top up | 6 Retry payment | "
                   + "7 Rate captain | 8 Notifications | 9 Change drop | 10 End early")) {
            case 1 -> {
                customer = choose(List.of(
                    world.customer(0), world.customer(1), world.customer(2), world.customer(3)));
                List<Ride> list = customer.getRideHistory();
                current = list.isEmpty() ? null : list.get(list.size() - 1);
            }
            case 2 -> book();
            case 3 -> System.out.println(trip().revealOtpTo(customer));
            case 4 ->
                rides.cancel(trip(), CancellationReason.CUSTOMER_CHANGED_PLANS, Party.CUSTOMER);
            case 5 -> customer.topUpWallet(Money.of(ask("Rupees")));
            case 6 ->
                System.out.println(rides.pay(trip(), choose(List.of(PaymentMethod.values()))));
            case 7 -> world.ratings().rateCaptain(trip(), number("Stars"));
            case 8 -> world.log().forUser(customer).forEach(System.out::println);
            case 9 -> rides.changeDestination(trip(), choose(places));
            case 10 -> System.out.println(rides.endEarly(trip()));
            default -> System.out.println("Unknown option");
        }
    }
    private void captainMenu() throws RideHailingException {
        Ride r = trip();
        switch (number("1 Manual offers | 2 Auto dispatch | 3 Arrive | 4 Start | 5 Finish | 6 "
                       + "No-show | 7 Withdraw | 8 Rate customer")) {
            case 1 ->
                rides.dispatch(
                    r, c -> ask(c + " to " + r.drop() + " Accept? y/n").equalsIgnoreCase("y"));
            case 2 -> rides.dispatch(r);
            case 3 -> rides.arrive(r);
            case 4 -> rides.start(r, number("OTP"));
            case 5 -> System.out.println(rides.finish(r));
            case 6 -> rides.cancel(r, CancellationReason.CUSTOMER_NO_SHOW, Party.CAPTAIN);
            case 7 -> rides.captainCancels(r);
            case 8 -> world.ratings().rateCustomer(r, number("Stars"));
            default -> System.out.println("Unknown option");
        }
    }
    private void dashboard() {
        EarningsService.DayEarnings day = world.earnings().day(clock.now().toLocalDate());
        for (Captain c : world.ratings().leaderboard())
            System.out.println(c + " " + c.status() + " at " + c.getLocation() + " earned "
                + day.earned(c) + " owes " + c.dues());
        System.out.println(day);
        if (current != null) {
            System.out.println(current.offers());
            System.out.println(current.timelineAsText());
            if (current.receipt() != null)
                System.out.println(current.receipt());
        }
    }
    private void time() {
        int n = number("Minutes to advance (0 jumps to pickup or drop)");
        if (n != 0) {
            clock.advance(n);
            return;
        }
        Ride r = trip();
        LocalDateTime t = switch (r.status()) {
            case CAPTAIN_ASSIGNED -> r.eta();
            case IN_PROGRESS -> r.expected();
            default -> throw new IllegalStateException("No current ETA");
        };
        if (clock.now().isBefore(t))
            clock.until(t);
    }
    public void run() {
        while (true) {
            System.out.println("\n" + clock.now() + " | " + customer + " at "
                + customer.getLocation() + " | wallet " + customer.getWalletBalance());
            if (current != null)
                System.out.println(current);
            try {
                switch (ask("1 Customer | 2 Captain | 3 Operations | 4 Clock | 0 Exit")) {
                    case "0" -> {
                        return;
                    }
                    case "1" -> customerMenu();
                    case "2" -> captainMenu();
                    case "3" -> dashboard();
                    case "4" -> time();
                    default -> System.out.println("Choose 0 to 4");
                }
            } catch (java.util.NoSuchElementException e) {
                return;
            } catch (RideHailingException | IllegalArgumentException | IllegalStateException
                | java.time.DateTimeException e) {
                System.out.println("Please check: " + e.getMessage());
            }
        }
    }
}
