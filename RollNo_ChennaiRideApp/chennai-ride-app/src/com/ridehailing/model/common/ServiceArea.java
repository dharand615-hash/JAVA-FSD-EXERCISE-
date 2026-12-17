package com.ridehailing.model.common;

import static com.ridehailing.model.common.ChennaiPlaces.*;

import com.ridehailing.exception.OutOfServiceAreaException;
import java.time.LocalDateTime;
import java.util.List;

public final class ServiceArea {
    private ServiceArea() {
    }
    public static void requireInside(Location p) throws OutOfServiceAreaException {
        if (p == null)
            throw new IllegalArgumentException("Missing location");
        if (p.latitude() < 12.8 || p.latitude() > 13.2 || p.longitude() < 80
            || p.longitude() > 80.32)
            throw new OutOfServiceAreaException(p + " outside Chennai Metro");
    }
    public static boolean hotspot(Location p) {
        return List.of(CHENNAI_CENTRAL, KOYAMBEDU, CHENNAI_AIRPORT)
            .stream()
            .anyMatch(l -> l.isWithinKm(p, 1.5));
    }
    public static boolean congested(Location p) {
        return List.of(T_NAGAR, KOYAMBEDU, PERUNGUDI, SHOLINGANALLUR)
            .stream()
            .anyMatch(l -> l.isWithinKm(p, 3));
    }
    public static boolean peak(LocalDateTime time) {
        int h = time.getHour();
        return h >= 8 && h < 11 || h >= 17 && h < 21;
    }
}
