package com.example.price.api;

import java.util.UUID;

public record BatchId(UUID value) {
    public static BatchId newId() { return new BatchId(UUID.randomUUID()); }
    @Override public String toString() { return value.toString(); }
}
