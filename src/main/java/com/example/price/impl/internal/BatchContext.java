package com.example.price.impl.internal;

import com.example.price.api.PriceRecord;

import java.util.ArrayList;
import java.util.List;

public final class BatchContext {
    public final String producer;
    public BatchState state = BatchState.STARTED;
    public final List<PriceRecord> staged = new ArrayList<>();

    public BatchContext(String producer) {
        this.producer = producer;
    }
}
