package com.reactive.bootcamp.domain.spi;

import reactor.core.publisher.Mono;

import java.util.List;

public interface CapacityGateway {
    Mono<Void> associateCapacities(Long bootcampId, List<Long> capacityIds);
}