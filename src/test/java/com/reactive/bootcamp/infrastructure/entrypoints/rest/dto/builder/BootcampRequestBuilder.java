package com.reactive.bootcamp.infrastructure.entrypoints.rest.dto.builder;

import com.reactive.bootcamp.infrastructure.entrypoints.rest.dto.BootcampRequest;

import java.time.LocalDate;
import java.util.List;

public class BootcampRequestBuilder {

    private String name = "Backend Java";
    private String description = "Reactive Java bootcamp";
    private LocalDate launchDate = LocalDate.of(2027, 2, 1);
    private Integer durationDays = 60;
    private List<Long> capacityIds = List.of(1L, 2L);

    public static BootcampRequestBuilder aBootcampRequest() {
        return new BootcampRequestBuilder();
    }

    public BootcampRequestBuilder withName(String name) {
        this.name = name;
        return this;
    }

    public BootcampRequestBuilder withDescription(String description) {
        this.description = description;
        return this;
    }

    public BootcampRequestBuilder withLaunchDate(LocalDate launchDate) {
        this.launchDate = launchDate;
        return this;
    }

    public BootcampRequestBuilder withDurationDays(Integer durationDays) {
        this.durationDays = durationDays;
        return this;
    }

    public BootcampRequestBuilder withCapacityIds(List<Long> capacityIds) {
        this.capacityIds = capacityIds;
        return this;
    }

    public BootcampRequest build() {
        return new BootcampRequest(name, description, launchDate, durationDays, capacityIds);
    }
}