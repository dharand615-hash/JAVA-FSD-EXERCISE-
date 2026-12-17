package com.ridehailing.model.payment;

import com.ridehailing.model.common.Money;
import com.ridehailing.model.user.Captain;

public final class CashPayment extends Payment {
    public PaymentMethod method() {
        return PaymentMethod.CASH;
    }
    public PaymentStatus pay(Money amount) {
        begin();
        return result(true, "Captain collected " + amount + " cash");
    }
}
