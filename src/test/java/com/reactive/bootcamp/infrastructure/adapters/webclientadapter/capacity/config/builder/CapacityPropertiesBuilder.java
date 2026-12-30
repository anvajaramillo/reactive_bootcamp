package com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.config.builder;

import com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.config.CapacityProperties;

import java.time.Duration;

public class CapacityPropertiesBuilder {

    private String baseUrl = "http://localhost:8082";
    private Duration timeout = Duration.ofSeconds(5);
    private Duration deleteTimeout = Duration.ofSeconds(20);

    public static CapacityPropertiesBuilder aCapacityProperties() {
        return new CapacityPropertiesBuilder();
    }

    public CapacityPropertiesBuilder withBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
        return this;
    }

    public CapacityPropertiesBuilder withTimeout(Duration timeout) {
        this.timeout = timeout;
        return this;
    }

    public CapacityPropertiesBuilder withDeleteTimeout(Duration deleteTimeout) {
        this.deleteTimeout = deleteTimeout;
        return this;
    }

    public CapacityProperties build() {
        return new CapacityProperties(baseUrl, timeout, deleteTimeout);
    }
}