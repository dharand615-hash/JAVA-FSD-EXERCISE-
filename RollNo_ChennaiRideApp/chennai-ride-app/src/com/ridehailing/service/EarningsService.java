package com.ridehailing.service;

import com.ridehailing.model.common.Money;
import com.ridehailing.model.payment.PaymentMethod;
import com.ridehailing.model.ride.FareReceipt;
import com.ridehailing.model.ride.OutstandingFee;
import com.ridehailing.model.user.Captain;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;

public final class EarningsService {
    public static final int COMMISSION_PERCENT = 20;
    public static final class DayEarnings {
        private final Map<Captain, Money> shares = new LinkedHashMap<>();
        private Money paid = Money.ZERO, cash = Money.ZERO, digital = Money.ZERO,
                      commission = Money.ZERO, gst = Money.ZERO;
        public Money earned(Captain c) {
            return shares.getOrDefault(c, Money.ZERO);
        }
        private Money credit(Captain c, Money amount) {
            Money cut = amount.percent(COMMISSION_PERCENT), net = amount.minus(cut);
            commission = commission.plus(cut);
            shares.merge(c, net, Money::plus);
            return net;
        }
        public Money totalEarned() {
            return shares.values().stream().reduce(Money.ZERO, Money::plus);
        }
        public boolean isBalanced() {
            return paid.equals(totalEarned().plus(commission).plus(gst))
                && paid.equals(cash.plus(digital));
        }
        public String toString() {
            return "Paid " + paid + " | cash " + cash + " | digital " + digital + "\nCaptains "
                + totalEarned() + " | commission " + commission + " | GST " + gst;
        }
    }
    private final Map<LocalDate, DayEarnings> days = new TreeMap<>();
    public DayEarnings day(LocalDate date) {
        return days.computeIfAbsent(date, k -> new DayEarnings());
    }
    public void record(LocalDate date, Captain captain, FareReceipt bill, PaymentMethod method) {
        DayEarnings d = day(date);
        Money retained = d.credit(captain, bill.rideAmount());
        // Allocate each historical charge to the captain who waited.
        for (OutstandingFee fee : bill.fees()) {
            Money net = d.credit(fee.captain(), fee.amount());
            if (captain.equals(fee.captain()))
                retained = retained.plus(net);
        }
        d.gst = d.gst.plus(bill.gst());
        d.paid = d.paid.plus(bill.total());
        if (method.isCash()) {
            d.cash = d.cash.plus(bill.total());
            captain.addDues(bill.total().minus(retained));
        } else
            d.digital = d.digital.plus(bill.total());
    }
    public boolean isBalanced() {
        return days.values().stream().allMatch(DayEarnings::isBalanced);
    }
}
