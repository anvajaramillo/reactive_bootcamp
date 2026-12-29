package com.reactive.bootcamp.infrastructure.entrypoints.rest.dto;

import java.util.List;

public record CapacityDetailResponse(Long id, String name, List<TechnologyDetailResponse> technologies) {
}