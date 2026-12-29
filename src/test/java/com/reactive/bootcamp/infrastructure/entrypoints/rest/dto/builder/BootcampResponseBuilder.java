package com.reactive.bootcamp.infrastructure.entrypoints.rest.dto.builder;

import com.reactive.bootcamp.infrastructure.entrypoints.rest.dto.BootcampResponse;

import java.time.LocalDate;
import java.util.List;

public class BootcampResponseBuilder {

    private Long id = 1L;
    private String name = "Backend Java";
    private String description = "Reactive Java bootcamp";
    private LocalDate launchDate = LocalDate.of(2027, 2, 1);
    private Integer durationDays = 60;
    private List<Long> capacityIds = List.of(1L, 2L);

    public static BootcampResponseBuilder aBootcampResponse() {
        return new BootcampResponseBuilder();
    }

    public BootcampResponseBuilder withId(Long id) {
        this.id = id;
        return this;
    }

    public BootcampResponseBuilder withName(String name) {
        this.name = name;
        return this;
    }

    public BootcampResponseBuilder withDescription(String description) {
        this.description = description;
        return this;
    }

    public BootcampResponseBuilder withLaunchDate(LocalDate launchDate) {
        this.launchDate = launchDate;
        return this;
    }

    public BootcampResponseBuilder withDurationDays(Integer durationDays) {
        this.durationDays = durationDays;
        return this;
    }

    public BootcampResponseBuilder withCapacityIds(List<Long> capacityIds) {
        this.capacityIds = capacityIds;
        return this;
    }

    public BootcampResponse build() {
        return new BootcampResponse(id, name, description, launchDate, durationDays, capacityIds);
    }
}