package com.reactive.bootcamp.domain.spi;

import com.reactive.bootcamp.domain.model.BootcampCapacities;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;

public interface CapacityGateway {
    Mono<Void> associateCapacities(Long bootcampId, List<Long> capacityIds);
    Flux<BootcampCapacities> findCapacitiesByBootcampIds(List<Long> bootcampIds);
    Mono<Void> deleteCapacitiesByBootcampId(Long bootcampId);
}