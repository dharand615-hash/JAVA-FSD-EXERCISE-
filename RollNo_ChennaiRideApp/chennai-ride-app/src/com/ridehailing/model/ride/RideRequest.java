package com.ridehailing.model.ride;

import com.ridehailing.model.common.Location;
import com.ridehailing.model.payment.PaymentMethod;
import com.ridehailing.model.user.Customer;
import com.ridehailing.model.vehicle.VehicleType;
import java.time.LocalDateTime;

public record RideRequest(Customer customer, Location pickup, Location drop, VehicleType type,
    int passengers, PaymentMethod method, String coupon, LocalDateTime requestedAt) {}
