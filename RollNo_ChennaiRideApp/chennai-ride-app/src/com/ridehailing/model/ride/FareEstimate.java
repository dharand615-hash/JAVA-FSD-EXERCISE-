package com.ridehailing.model.ride;

import com.ridehailing.model.common.Money;
import java.math.BigDecimal;

public record FareEstimate(BigDecimal surge, long minutes, Money total) {
    public String toString() {
        return "surge " + surge + "x | trip ETA " + minutes + " min | " + total;
    }
}
