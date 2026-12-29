package com.reactive.bootcamp.domain.model;

import java.time.LocalDate;
import java.util.List;

public record Bootcamp(Long id, String name, String description, LocalDate launchDate, Integer durationDays,
                       List<Long> capacityIds) {

    public static Bootcamp aBootcamp(Bootcamp bootcamp, List<Long> capacityIds) {
        return new Bootcamp(
                bootcamp.id(),
                bootcamp.name(),
                bootcamp.description(),
                bootcamp.launchDate(),
                bootcamp.durationDays(),
                capacityIds);
    }
}