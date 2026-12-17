package com.ridehailing.model.common;

import java.util.Objects;

public record Location(String name, double latitude, double longitude) {
    public Location {
        if (name == null || name.isBlank()
            || !(Math.abs(latitude) <= 90 && Math.abs(longitude) <= 180))
            throw new IllegalArgumentException("Invalid location");
    }
    public double distanceTo(Location b) {
        double p = Math.toRadians(latitude), q = Math.toRadians(b.latitude);
        double a = Math.pow(Math.sin((q - p) / 2), 2)
            + Math.cos(p) * Math.cos(q)
                * Math.pow(Math.sin(Math.toRadians(b.longitude - longitude) / 2), 2);
        return 12742 * Math.asin(Math.sqrt(Math.min(1, a)));
    }
    public boolean isWithinKm(Location b, double km) {
        return distanceTo(b) <= km;
    }
    public boolean isWithinMeters(Location b, double m) {
        return isWithinKm(b, m / 1000);
    }
    public Location pointTowards(Location b, double f, String label) {
        if (!(f >= 0 && f <= 1))
            throw new IllegalArgumentException("Invalid fraction");
        return new Location(label, latitude + (b.latitude - latitude) * f,
            longitude + (b.longitude - longitude) * f);
    }
    public boolean equals(Object o) {
        return o instanceof Location l && Double.compare(latitude, l.latitude) == 0
            && Double.compare(longitude, l.longitude) == 0;
    }
    public int hashCode() {
        return Objects.hash(latitude, longitude);
    }
    public String toString() {
        return name;
    }
}
