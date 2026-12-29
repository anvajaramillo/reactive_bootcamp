package com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.dto.builder;

import com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.dto.BootcampCapacitiesResponse;
import com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.dto.CapacityResponse;

import java.util.List;

import static com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.dto.builder.CapacityResponseBuilder.aCapacityResponse;

public class BootcampCapacitiesResponseBuilder {

    private Long bootcampId = 1L;
    private List<CapacityResponse> capacities = List.of(aCapacityResponse().build());

    public static BootcampCapacitiesResponseBuilder aBootcampCapacitiesResponse() {
        return new BootcampCapacitiesResponseBuilder();
    }

    public BootcampCapacitiesResponseBuilder withBootcampId(Long bootcampId) {
        this.bootcampId = bootcampId;
        return this;
    }

    public BootcampCapacitiesResponseBuilder withCapacities(List<CapacityResponse> capacities) {
        this.capacities = capacities;
        return this;
    }

    public BootcampCapacitiesResponse build() {
        return new BootcampCapacitiesResponse(bootcampId, capacities);
    }
}