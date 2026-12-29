package com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.config;

import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.bulkhead.BulkheadRegistry;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryRegistry;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CapacityResilienceConfig {

    public static final String CAPACITY_INSTANCE = "capacity";

    @Bean
    public CircuitBreaker capacityCircuitBreaker(CircuitBreakerRegistry circuitBreakerRegistry) {
        return circuitBreakerRegistry.circuitBreaker(CAPACITY_INSTANCE);
    }

    @Bean
    public Bulkhead capacityBulkhead(BulkheadRegistry bulkheadRegistry) {
        return bulkheadRegistry.bulkhead(CAPACITY_INSTANCE);
    }

    @Bean
    public Retry capacityRetry(RetryRegistry retryRegistry) {
        return retryRegistry.retry(CAPACITY_INSTANCE);
    }
}