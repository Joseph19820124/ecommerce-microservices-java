package com.ecommerce.notification.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.springframework.stereotype.Service;

@Service
public class NotificationLog {

    public record Event(Instant at, String type, String orderId, String message) {
    }

    private final List<Event> events = Collections.synchronizedList(new ArrayList<>());

    public void add(String type, String orderId, String message) {
        events.add(new Event(Instant.now(), type, orderId, message));
        if (events.size() > 500) {
            events.subList(0, 100).clear();
        }
    }

    public List<Event> recent() {
        synchronized (events) {
            int n = events.size();
            int from = Math.max(0, n - 50);
            return List.copyOf(events.subList(from, n));
        }
    }
}
