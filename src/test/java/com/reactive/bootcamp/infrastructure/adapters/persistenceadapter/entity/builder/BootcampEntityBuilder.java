package com.reactive.bootcamp.infrastructure.adapters.persistenceadapter.entity.builder;

import com.reactive.bootcamp.infrastructure.adapters.persistenceadapter.entity.BootcampEntity;

import java.time.LocalDate;

public class BootcampEntityBuilder {

    private Long id = 1L;
    private String name = "Backend Java";
    private String description = "Reactive Java bootcamp";
    private LocalDate launchDate = LocalDate.of(2027, 2, 1);
    private Integer durationDays = 60;
    private Integer capacityCount = 2;

    public static BootcampEntityBuilder aBootcampEntity() {
        return new BootcampEntityBuilder();
    }

    public BootcampEntityBuilder withId(Long id) {
        this.id = id;
        return this;
    }

    public BootcampEntityBuilder withName(String name) {
        this.name = name;
        return this;
    }

    public BootcampEntityBuilder withDescription(String description) {
        this.description = description;
        return this;
    }

    public BootcampEntityBuilder withLaunchDate(LocalDate launchDate) {
        this.launchDate = launchDate;
        return this;
    }

    public BootcampEntityBuilder withDurationDays(Integer durationDays) {
        this.durationDays = durationDays;
        return this;
    }

    public BootcampEntityBuilder withCapacityCount(Integer capacityCount) {
        this.capacityCount = capacityCount;
        return this;
    }

    public BootcampEntity build() {
        return new BootcampEntity(id, name, description, launchDate, durationDays, capacityCount);
    }
}