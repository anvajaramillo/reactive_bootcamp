package com.reactive.bootcamp.domain.model;

import java.time.LocalDate;
import java.util.List;

public record BootcampDetail(Long id, String name, String description, LocalDate launchDate, Integer durationDays,
                             List<Capacity> capacities) {

    public static BootcampDetail aBootcampDetail(Bootcamp bootcamp, List<Capacity> capacities) {
        return new BootcampDetail(
                bootcamp.id(),
                bootcamp.name(),
                bootcamp.description(),
                bootcamp.launchDate(),
                bootcamp.durationDays(),
                capacities);
    }
}