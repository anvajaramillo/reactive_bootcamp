package com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.dto;

import java.util.List;

public record BootcampCapacitiesResponse(Long bootcampId, List<CapacityResponse> capacities) {
}