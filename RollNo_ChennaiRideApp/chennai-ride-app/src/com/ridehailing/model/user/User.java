package com.ridehailing.model.user;

import com.ridehailing.model.common.Location;

public abstract class User {
    private final String id, name, phone;
    private Location location;
    private int count, total;
    protected User(String id, String name, String phone, Location location) {
        if (name == null || name.isBlank() || phone == null
            || !phone.matches("\\+91 [0-9]{5} [0-9]{5}"))
            throw new IllegalArgumentException("Invalid name or phone");
        this.id = id;
        this.name = name;
        this.phone = phone;
        moveTo(location);
    }
    protected final void moveTo(Location p) {
        if (p == null)
            throw new IllegalArgumentException("Missing location");
        location = p;
    }
    public abstract String getRole();
    public final String getId() {
        return id;
    }
    public final String getName() {
        return name;
    }
    public final String getPhone() {
        return phone;
    }
    public final Location getLocation() {
        return location;
    }
    public final void receiveRating(int stars) {
        if (stars < 1 || stars > 5)
            throw new IllegalArgumentException("Stars must be 1 to 5");
        count++;
        total += stars;
    }
    public final int getRatingCount() {
        return count;
    }
    public final double getAverageRating() {
        return count == 0 ? 0 : (double) total / count;
    }
    public final boolean equals(Object o) {
        return o instanceof User u && id.equals(u.id);
    }
    public final int hashCode() {
        return id.hashCode();
    }
    public String toString() {
        return id + " " + name;
    }
}
