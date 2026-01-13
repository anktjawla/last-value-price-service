package com.example.price.api;

/**
 * Marker interface combining both Producer and Consumer APIs.
 * This allows the service to be injected or passed around as a single dependency,
 * while still keeping producer/consumer responsibilities separated.
 */
public interface LastPriceService extends ProducerClient, ConsumerClient {}
