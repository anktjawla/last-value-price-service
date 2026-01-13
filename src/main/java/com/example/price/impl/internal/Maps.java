package com.example.price.impl.internal;

import com.example.price.api.LastPriceView;
import com.example.price.api.PriceRecord;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Helper to merge staged records into a new last-price snapshot.
 * Copy-on-write: readers swap to this immutable snapshot atomically.
 */
public final class Maps {

    public static Map<String, LastPriceView> merge(
            Map<String, LastPriceView> current,
            List<PriceRecord> staged) {

        // Start from a copy of current snapshot.
        Map<String, LastPriceView> next = new HashMap<>(current);

        for (PriceRecord r : staged) {
            LastPriceView existing = next.get(r.id());
            LocalDateTime asOf = r.asOf();
            if (existing == null || asOf.isAfter(existing.asOf())) {
                next.put(r.id(), new LastPriceView(r.id(), r.asOf(), r.payload()));
            }
        }
        // Return as an unmodifiable snapshot for safety.
        return Map.copyOf(next);
    }
}
