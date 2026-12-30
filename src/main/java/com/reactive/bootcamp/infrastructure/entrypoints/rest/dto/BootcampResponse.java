package com.reactive.bootcamp.infrastructure.entrypoints.rest.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDate;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record BootcampResponse(Long id, String name, String description, LocalDate launchDate, Integer durationDays,
                               List<Long> capacityIds) {
}