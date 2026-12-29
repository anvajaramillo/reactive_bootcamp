package com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.dto;

import java.util.List;

public record CapacityResponse(Long id, String name, List<TechnologyResponse> technologies) {
}