package com.ridehailing.exception;

public class InvalidOtpException extends RideHailingException {
    private final int attemptsLeft;
    public InvalidOtpException(int left) {
        super("Wrong OTP. Attempts remaining: " + left);
        attemptsLeft = left;
    }
    public int getAttemptsLeft() {
        return attemptsLeft;
    }
}
