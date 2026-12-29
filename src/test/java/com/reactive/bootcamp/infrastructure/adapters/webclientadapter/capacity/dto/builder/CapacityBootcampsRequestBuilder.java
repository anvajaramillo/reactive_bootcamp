package com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.dto.builder;

import com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.dto.CapacityBootcampRequest;
import com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.dto.CapacityBootcampsRequest;

import java.util.List;

import static com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.dto.builder.CapacityBootcampRequestBuilder.aCapacityBootcampRequest;

public class CapacityBootcampsRequestBuilder {

    private List<CapacityBootcampRequest> capacityBootcamps = List.of(aCapacityBootcampRequest().build());

    public static CapacityBootcampsRequestBuilder aCapacityBootcampsRequest() {
        return new CapacityBootcampsRequestBuilder();
    }

    public CapacityBootcampsRequestBuilder withCapacityBootcamps(List<CapacityBootcampRequest> capacityBootcamps) {
        this.capacityBootcamps = capacityBootcamps;
        return this;
    }

    public CapacityBootcampsRequest build() {
        return new CapacityBootcampsRequest(capacityBootcamps);
    }
}