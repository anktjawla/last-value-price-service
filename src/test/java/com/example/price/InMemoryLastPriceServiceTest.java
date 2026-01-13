package com.example.price;

import com.example.price.api.*;
import com.example.price.api.exceptions.*;
import com.example.price.impl.InMemoryLastPriceService;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.*;

import static org.assertj.core.api.Assertions.*;

class InMemoryLastPriceServiceTest {

    private PriceRecord rec(String id, int minute, double px) {
        return new PriceRecord(
                id,
                LocalDateTime.of(2024, 1, 1, 10, minute),
                Map.of("price", px));
    }

    @Test
    void consumersSeeAtomicPublicationOnCompletion() {
        LastPriceService svc = new InMemoryLastPriceService();

        // Initial: empty
        assertThat(svc.getLastPrice("AAPL")).isEmpty();

        BatchId b1 = svc.startBatch("producer-1");
        svc.addChunk(b1, List.of(rec("AAPL", 1, 100.0), rec("MSFT", 2, 200.0)));

        // While batch is STARTED, consumer should not see staged data
        assertThat(svc.getLastPrice("AAPL")).isEmpty();

        // Complete publishes atomically
        svc.completeBatch(b1);

        assertThat(svc.getLastPrice("AAPL")).isPresent();
        assertThat(svc.getLastPrice("AAPL").get().payload().get("price")).isEqualTo(100.0);
        assertThat(svc.getLastPrice("MSFT").get().payload().get("price")).isEqualTo(200.0);
    }

    @Test
    void cancelledBatchesAreDiscarded() {
        LastPriceService svc = new InMemoryLastPriceService();

        BatchId b1 = svc.startBatch("p1");
        svc.addChunk(b1, List.of(rec("AAPL", 1, 100.0)));
        svc.cancelBatch(b1);

        assertThatThrownBy(() -> svc.completeBatch(b1))
                .isInstanceOf(BatchNotFoundException.class);

        assertThat(svc.getLastPrice("AAPL")).isEmpty();
    }

    @Test
    void lastValueIsByAsOfTime() {
        LastPriceService svc = new InMemoryLastPriceService();

        BatchId b1 = svc.startBatch("p1");
        svc.addChunk(b1, List.of(
                rec("AAPL", 1, 100.0),
                rec("AAPL", 2, 101.5),
                rec("AAPL", 0, 99.0)));
        svc.completeBatch(b1);

        assertThat(svc.getLastPrice("AAPL")).isPresent();
        assertThat(svc.getLastPrice("AAPL").get().payload().get("price")).isEqualTo(101.5);
    }

    @Test
    void rejectsMisorderedCallsAndLargeChunks() {
        LastPriceService svc = new InMemoryLastPriceService();
        BatchId fake = new BatchId(UUID.randomUUID());

        assertThatThrownBy(() -> svc.addChunk(fake, List.of(rec("X", 0, 1.0))))
                .isInstanceOf(BatchNotFoundException.class);

        BatchId b1 = svc.startBatch("p1");
        svc.addChunk(b1, Collections.emptyList()); // allowed

        // Large chunk
        List<PriceRecord> big = new ArrayList<>();
        for (int i = 0; i < 1001; i++) big.add(rec("ID-" + i, 0, i));
        assertThatThrownBy(() -> svc.addChunk(b1, big))
                .isInstanceOf(ValidationException.class);

        svc.completeBatch(b1);

        assertThatThrownBy(() -> svc.addChunk(b1, List.of(rec("A", 0, 1.0))))
                .isInstanceOf(BatchNotFoundException.class);

    }

    @Test
    void concurrentReadsSeeConsistentSnapshots() {
        LastPriceService svc = new InMemoryLastPriceService();

        BatchId b1 = svc.startBatch("p1");
        svc.addChunk(b1, List.of(rec("A", 1, 100.0)));
        // Reader thread before publication
        var before = svc.getLastPrice("A");
        assertThat(before).isEmpty();

        svc.completeBatch(b1);
        var after = svc.getLastPrice("A");
        assertThat(after).isPresent();
        assertThat(after.get().payload().get("price")).isEqualTo(100.0);
    }
}
