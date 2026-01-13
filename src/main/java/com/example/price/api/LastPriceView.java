package com.example.price.api;

import java.time.LocalDateTime;
import java.util.Map;

public record LastPriceView(String id, LocalDateTime asOf, Map<String, Object> payload) {}
