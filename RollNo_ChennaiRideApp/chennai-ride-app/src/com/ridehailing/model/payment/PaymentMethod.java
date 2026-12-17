package com.ridehailing.model.payment;

public enum PaymentMethod {
    UPI,
    CASH,
    WALLET;
    public boolean isCash() {
        return this == CASH;
    }
}
