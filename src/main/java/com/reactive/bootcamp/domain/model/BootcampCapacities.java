package com.reactive.bootcamp.domain.model;

import java.util.List;

public record BootcampCapacities(Long bootcampId, List<Capacity> capacities) {
}