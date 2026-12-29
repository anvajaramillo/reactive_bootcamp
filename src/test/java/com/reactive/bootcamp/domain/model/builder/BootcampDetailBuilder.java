package com.reactive.bootcamp.domain.model.builder;

import com.reactive.bootcamp.domain.model.BootcampDetail;
import com.reactive.bootcamp.domain.model.Capacity;

import java.time.LocalDate;
import java.util.List;

import static com.reactive.bootcamp.domain.model.builder.CapacityBuilder.aCapacity;

public class BootcampDetailBuilder {

    private Long id = 1L;
    private String name = "Backend Java";
    private String description = "Reactive Java bootcamp";
    private LocalDate launchDate = LocalDate.of(2027, 2, 1);
    private Integer durationDays = 60;
    private List<Capacity> capacities = List.of(aCapacity().build());

    public static BootcampDetailBuilder aBootcampDetail() {
        return new BootcampDetailBuilder();
    }

    public BootcampDetailBuilder withId(Long id) {
        this.id = id;
        return this;
    }

    public BootcampDetailBuilder withName(String name) {
        this.name = name;
        return this;
    }

    public BootcampDetailBuilder withDescription(String description) {
        this.description = description;
        return this;
    }

    public BootcampDetailBuilder withLaunchDate(LocalDate launchDate) {
        this.launchDate = launchDate;
        return this;
    }

    public BootcampDetailBuilder withDurationDays(Integer durationDays) {
        this.durationDays = durationDays;
        return this;
    }

    public BootcampDetailBuilder withCapacities(List<Capacity> capacities) {
        this.capacities = capacities;
        return this;
    }

    public BootcampDetail build() {
        return new BootcampDetail(id, name, description, launchDate, durationDays, capacities);
    }
}