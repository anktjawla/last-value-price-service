package com.example.price.impl;

import com.example.price.api.*;
import com.example.price.api.exceptions.*;
import com.example.price.impl.internal.*;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * In-memory, thread-safe implementation.
 * - Readers get a volatile immutable snapshot (copy-on-write).
 * - Writers stage per-batch and publish atomically on completion.
 * - Multiple batches can be staged concurrently; publication is serialized.
 */
public final class InMemoryLastPriceService implements LastPriceService {

    private static final int MAX_CHUNK_SIZE = 1000;

    // Volatile reference to the immutable snapshot visible to consumers.
    private volatile Map<String, LastPriceView> snapshot = Map.of();

    // Active batches by id (staging area).
    private final Map<UUID, BatchContext> batches = new ConcurrentHashMap<>();

    // Serialize publications to snapshot.
    private final ReentrantReadWriteLock publishLock = new ReentrantReadWriteLock();

    @Override
    public BatchId startBatch(String producer) {
        Objects.requireNonNull(producer, "producer");
        BatchId id = BatchId.newId();
        batches.put(id.value(), new BatchContext(producer));
        return id;
    }

    @Override
    public void addChunk(BatchId batchId, List<PriceRecord> chunk) {
        Objects.requireNonNull(batchId, "batchId");
        Objects.requireNonNull(chunk, "chunk");

        BatchContext ctx = batches.get(batchId.value());
        if (ctx == null) throw new BatchNotFoundException("Batch not found: " + batchId);

        if (ctx.state != BatchState.STARTED) {
            throw new InvalidBatchStateException("Batch is not in STARTED state: " + ctx.state);
        }
        if (chunk.isEmpty()) return; // allow empty chunks, no-op

        if (chunk.size() > MAX_CHUNK_SIZE) {
            throw new ValidationException("Chunk size " + chunk.size() + " exceeds max " + MAX_CHUNK_SIZE);
        }
        // Validate records
        for (PriceRecord r : chunk) {
            if (r.id().isBlank()) throw new ValidationException("Record id must not be blank");
            if (r.payload().isEmpty()) throw new ValidationException("Record payload must not be empty");
        }
        // Stage
        ctx.staged.addAll(chunk);
    }

    @Override
    public void completeBatch(BatchId batchId) {
        BatchContext ctx = batches.get(batchId.value());
        if (ctx == null) throw new BatchNotFoundException("Batch not found: " + batchId);
        if (ctx.state != BatchState.STARTED) {
            throw new InvalidBatchStateException("Batch is not in STARTED state: " + ctx.state);
        }

        // Publish atomically: acquire write lock, compute new snapshot, swap.
        publishLock.writeLock().lock();
        try {
            Map<String, LastPriceView> next = Maps.merge(snapshot, ctx.staged);
            snapshot = next; // atomic swap
            ctx.state = BatchState.COMPLETED;
            batches.remove(batchId.value()); // cleanup
        } finally {
            publishLock.writeLock().unlock();
        }
    }

    @Override
    public void cancelBatch(BatchId batchId) {
        BatchContext ctx = batches.get(batchId.value());
        if (ctx == null) throw new BatchNotFoundException("Batch not found: " + batchId);
        if (ctx.state != BatchState.STARTED) {
            throw new InvalidBatchStateException("Batch is not in STARTED state: " + ctx.state);
        }
        ctx.state = BatchState.CANCELLED;
        batches.remove(batchId.value()); // discard staged data
    }

    @Override
    public Optional<LastPriceView> getLastPrice(String id) {
        Objects.requireNonNull(id, "id");
        // Readers get immutable snapshot without locking (volatile read).
        return Optional.ofNullable(snapshot.get(id));
    }
}
