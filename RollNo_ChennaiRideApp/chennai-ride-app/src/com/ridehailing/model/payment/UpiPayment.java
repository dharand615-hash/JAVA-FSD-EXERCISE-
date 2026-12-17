package com.ridehailing.model.payment;

import com.ridehailing.model.common.Money;
import com.ridehailing.model.user.Customer;
import java.time.LocalDateTime;
import java.util.Random;

public final class UpiPayment extends Payment {
    private final Random random;
    private final boolean outage;
    public UpiPayment(Customer c, LocalDateTime t, Random random) {
        this.random = random;
        outage = c.getUpiId().endsWith("@okbank") && t.getHour() == 18;
    }
    public PaymentMethod method() {
        return PaymentMethod.UPI;
    }
    public PaymentStatus pay(Money amount) {
        begin();
        if (outage)
            return result(false, "UPI bank unavailable");
        return result(
            true, "UPI " + amount + " reference " + random.nextLong(100000000000L, 1000000000000L));
    }
}
