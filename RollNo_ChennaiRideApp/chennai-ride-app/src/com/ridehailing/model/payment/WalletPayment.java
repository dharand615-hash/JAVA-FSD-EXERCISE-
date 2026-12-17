package com.ridehailing.model.payment;

import com.ridehailing.exception.InsufficientWalletBalanceException;
import com.ridehailing.model.common.Money;
import com.ridehailing.model.user.Customer;

public final class WalletPayment extends Payment {
    private final Customer customer;
    public WalletPayment(Customer c) {
        customer = c;
    }
    public PaymentMethod method() {
        return PaymentMethod.WALLET;
    }
    public PaymentStatus pay(Money amount) throws InsufficientWalletBalanceException {
        begin();
        try {
            customer.debitWallet(amount);
            return result(true, "Wallet debited " + amount);
        } catch (InsufficientWalletBalanceException e) {
            result(false, e.getMessage());
            throw e;
        }
    }
}
