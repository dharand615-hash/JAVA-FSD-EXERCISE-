package com.ridehailing.model.payment;

abstract class Payment implements Payable {
    private PaymentStatus status = PaymentStatus.NOT_ATTEMPTED;
    private String message = "Not attempted";
    protected final void begin() {
        if (status != PaymentStatus.NOT_ATTEMPTED)
            throw new IllegalStateException("Payment already attempted");
        status = PaymentStatus.FAILED;
    }
    protected final PaymentStatus result(boolean ok, String text) {
        message = text;
        status = ok ? PaymentStatus.SUCCESS : PaymentStatus.FAILED;
        return status;
    }
    public final PaymentStatus status() {
        return status;
    }
    public final String resultMessage() {
        return message;
    }
}
