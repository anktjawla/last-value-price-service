package com.example.price;

import com.example.price.api.*;
import com.example.price.impl.InMemoryLastPriceService;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.List;

public class LastPriceApplication {

    private static final System.Logger LOG = System.getLogger(LastPriceApplication.class.getName());

    public static void main(String[] args) {
        LastPriceService service = new InMemoryLastPriceService();

        // Producer publishes a batch
        BatchId batch = service.startBatch("producer-1");
        service.addChunk(batch, List.of(
                new PriceRecord("AAPL", LocalDateTime.now(), Map.of("price", 150.0))
        ));
        service.completeBatch(batch);

        // Consumer retrieves last price
        service.getLastPrice("AAPL").ifPresent(view ->
                LOG.log(System.Logger.Level.INFO, () -> "Last price: " + view.payload().get("price"))
        );
    }
}
