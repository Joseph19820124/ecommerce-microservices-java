package com.ecommerce.notification.web;

import java.util.List;
import java.util.Map;

import com.ecommerce.notification.service.NotificationLog;
import com.ecommerce.notification.service.NotificationLog.Event;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class NotificationController {

    private final NotificationLog log;

    public NotificationController(NotificationLog log) {
        this.log = log;
    }

    @GetMapping("/info")
    public Map<String, Object> info() {
        return Map.of("service", "notification-service", "status", "ok");
    }

    public record EventRequest(String type, String orderId, String message) {
    }

    @PostMapping("/events")
    public Map<String, Object> event(@RequestBody EventRequest body) {
        log.add(body.type(), body.orderId(), body.message());
        return Map.of("accepted", true, "type", body.type(), "orderId", body.orderId());
    }

    @GetMapping("/events/recent")
    public List<Event> recent() {
        return log.recent();
    }
}
