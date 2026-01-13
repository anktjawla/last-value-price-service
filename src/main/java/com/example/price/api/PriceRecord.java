package com.example.price.api;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.Objects;

public record PriceRecord(String id, LocalDateTime asOf, Map<String, Object> payload) {
    public PriceRecord {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(asOf, "asOf");
        Objects.requireNonNull(payload, "payload");
        if (id.isBlank()) throw new IllegalArgumentException("id must not be blank");

        // defensive immutable copy
        payload = Map.copyOf(payload);
    }
}
