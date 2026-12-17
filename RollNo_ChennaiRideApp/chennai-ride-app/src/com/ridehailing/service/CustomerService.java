package com.ridehailing.service;

import com.ridehailing.model.user.Customer;
import java.util.ArrayList;
import java.util.List;

public final class CustomerService {
    private final List<Customer> users = new ArrayList<>();
    public void register(Customer user) {
        if (users.stream().anyMatch(u -> u.getPhone().equals(user.getPhone())))
            throw new IllegalArgumentException("Duplicate registration");
        users.add(user);
    }
    public List<Customer> all() {
        return List.copyOf(users);
    }
}
