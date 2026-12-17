package com.ridehailing.service;

import com.ridehailing.model.user.Captain;
import java.util.ArrayList;
import java.util.List;

public final class CaptainService {
    private final List<Captain> users = new ArrayList<>();
    public void register(Captain user) {
        if (users.stream().anyMatch(u
                -> u.getPhone().equals(user.getPhone())
                    || u.getVehicle().equals(user.getVehicle())))
            throw new IllegalArgumentException("Duplicate registration");
        users.add(user);
    }
    public List<Captain> all() {
        return List.copyOf(users);
    }
}
