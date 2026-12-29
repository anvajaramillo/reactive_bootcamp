package com.reactive.bootcamp.infrastructure.entrypoints.rest.dto;

import java.time.LocalDate;
import java.util.List;

public record BootcampDetailResponse(Long id, String name, String description, LocalDate launchDate,
                                     Integer durationDays, List<CapacityDetailResponse> capacities) {
}