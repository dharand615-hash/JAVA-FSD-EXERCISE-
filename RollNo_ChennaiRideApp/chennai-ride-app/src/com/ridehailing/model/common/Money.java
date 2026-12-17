package com.ridehailing.model.common;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Locale;

public final class Money {
    public static final Money ZERO = of(0);
    private final BigDecimal value;
    private Money(BigDecimal v) {
        if (v.signum() < 0)
            throw new IllegalArgumentException("Negative money");
        value = v.setScale(2, RoundingMode.HALF_UP);
    }
    public static Money of(long n) {
        return of(BigDecimal.valueOf(n));
    }
    public static Money of(String n) {
        return of(new BigDecimal(n));
    }
    public static Money of(BigDecimal n) {
        return new Money(n);
    }
    public Money plus(Money m) {
        return of(value.add(m.value));
    }
    public Money minus(Money m) {
        return of(value.subtract(m.value));
    }
    public Money times(double factor) {
        return times(BigDecimal.valueOf(factor));
    }
    public Money times(long factor) {
        return times(BigDecimal.valueOf(factor));
    }
    public Money times(BigDecimal factor) {
        return of(value.multiply(factor));
    }
    public Money percent(int n) {
        return times(BigDecimal.valueOf(n, 2));
    }
    public boolean isGreaterThan(Money m) {
        return value.compareTo(m.value) > 0;
    }
    public boolean isLessThan(Money m) {
        return value.compareTo(m.value) < 0;
    }
    public Money min(Money m) {
        return isLessThan(m) ? this : m;
    }
    public Money max(Money m) {
        return isGreaterThan(m) ? this : m;
    }
    public boolean isZero() {
        return value.signum() == 0;
    }
    public boolean equals(Object o) {
        return o instanceof Money m && value.equals(m.value);
    }
    public int hashCode() {
        return value.hashCode();
    }
    public String toString() {
        return String.format(Locale.US, "₹%,.2f", value);
    }
}
