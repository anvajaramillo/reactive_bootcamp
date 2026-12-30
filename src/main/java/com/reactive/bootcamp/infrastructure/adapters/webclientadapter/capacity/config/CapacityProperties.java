package com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.time.Duration;

@ConfigurationProperties("capacity-service")
public record CapacityProperties(String baseUrl, @DefaultValue("5s") Duration timeout,
                                 @DefaultValue("20s") Duration deleteTimeout) {
}