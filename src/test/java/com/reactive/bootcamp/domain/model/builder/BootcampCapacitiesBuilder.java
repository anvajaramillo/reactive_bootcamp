package com.reactive.bootcamp.domain.model.builder;

import com.reactive.bootcamp.domain.model.BootcampCapacities;
import com.reactive.bootcamp.domain.model.Capacity;

import java.util.List;

import static com.reactive.bootcamp.domain.model.builder.CapacityBuilder.aCapacity;

public class BootcampCapacitiesBuilder {

    private Long bootcampId = 1L;
    private List<Capacity> capacities = List.of(aCapacity().build());

    public static BootcampCapacitiesBuilder aBootcampCapacities() {
        return new BootcampCapacitiesBuilder();
    }

    public BootcampCapacitiesBuilder withBootcampId(Long bootcampId) {
        this.bootcampId = bootcampId;
        return this;
    }

    public BootcampCapacitiesBuilder withCapacities(List<Capacity> capacities) {
        this.capacities = capacities;
        return this;
    }

    public BootcampCapacities build() {
        return new BootcampCapacities(bootcampId, capacities);
    }
}