package com.reactive.bootcamp.domain.model.builder;

import com.reactive.bootcamp.domain.model.Bootcamp;

import java.time.LocalDate;
import java.util.List;

public class BootcampBuilder {

    private Long id = 1L;
    private String name = "Backend Java";
    private String description = "Reactive Java bootcamp";
    private LocalDate launchDate = LocalDate.of(2027, 2, 1);
    private Integer durationDays = 60;
    private List<Long> capacityIds = List.of(1L, 2L);

    public static BootcampBuilder aBootcamp() {
        return new BootcampBuilder();
    }

    public BootcampBuilder withId(Long id) {
        this.id = id;
        return this;
    }

    public BootcampBuilder withName(String name) {
        this.name = name;
        return this;
    }

    public BootcampBuilder withDescription(String description) {
        this.description = description;
        return this;
    }

    public BootcampBuilder withLaunchDate(LocalDate launchDate) {
        this.launchDate = launchDate;
        return this;
    }

    public BootcampBuilder withDurationDays(Integer durationDays) {
        this.durationDays = durationDays;
        return this;
    }

    public BootcampBuilder withCapacityIds(List<Long> capacityIds) {
        this.capacityIds = capacityIds;
        return this;
    }

    public Bootcamp build() {
        return new Bootcamp(id, name, description, launchDate, durationDays, capacityIds);
    }
}