package com.ridehailing.notification;

import com.ridehailing.model.user.User;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class NotificationLog {
    private final Map<User, List<String>> messages = new LinkedHashMap<>();
    public void add(User user, String entry) {
        messages.computeIfAbsent(user, k -> new ArrayList<>()).add(entry);
    }
    public List<String> forUser(User user) {
        return List.copyOf(messages.getOrDefault(user, List.of()));
    }
}
