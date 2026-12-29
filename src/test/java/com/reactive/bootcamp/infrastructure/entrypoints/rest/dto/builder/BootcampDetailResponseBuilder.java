package com.reactive.bootcamp.infrastructure.entrypoints.rest.dto.builder;

import com.reactive.bootcamp.infrastructure.entrypoints.rest.dto.BootcampDetailResponse;
import com.reactive.bootcamp.infrastructure.entrypoints.rest.dto.CapacityDetailResponse;

import java.time.LocalDate;
import java.util.List;

import static com.reactive.bootcamp.infrastructure.entrypoints.rest.dto.builder.CapacityDetailResponseBuilder.aCapacityDetailResponse;

public class BootcampDetailResponseBuilder {

    private Long id = 1L;
    private String name = "Backend Java";
    private String description = "Reactive Java bootcamp";
    private LocalDate launchDate = LocalDate.of(2027, 2, 1);
    private Integer durationDays = 60;
    private List<CapacityDetailResponse> capacities = List.of(aCapacityDetailResponse().build());

    public static BootcampDetailResponseBuilder aBootcampDetailResponse() {
        return new BootcampDetailResponseBuilder();
    }

    public BootcampDetailResponseBuilder withId(Long id) {
        this.id = id;
        return this;
    }

    public BootcampDetailResponseBuilder withName(String name) {
        this.name = name;
        return this;
    }

    public BootcampDetailResponseBuilder withDescription(String description) {
        this.description = description;
        return this;
    }

    public BootcampDetailResponseBuilder withLaunchDate(LocalDate launchDate) {
        this.launchDate = launchDate;
        return this;
    }

    public BootcampDetailResponseBuilder withDurationDays(Integer durationDays) {
        this.durationDays = durationDays;
        return this;
    }

    public BootcampDetailResponseBuilder withCapacities(List<CapacityDetailResponse> capacities) {
        this.capacities = capacities;
        return this;
    }

    public BootcampDetailResponse build() {
        return new BootcampDetailResponse(id, name, description, launchDate, durationDays, capacities);
    }
}