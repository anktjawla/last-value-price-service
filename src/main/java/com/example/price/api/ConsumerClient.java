package com.example.price.api;

import java.util.Optional;

public interface ConsumerClient {
    Optional<LastPriceView> getLastPrice(String id);
}
