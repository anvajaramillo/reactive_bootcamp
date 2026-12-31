package com.reactive.bootcamp.infrastructure.adapters.webclientadapter.report.dto.builder;

import com.reactive.bootcamp.infrastructure.adapters.webclientadapter.report.dto.BootcampReportRequest;
import com.reactive.bootcamp.infrastructure.adapters.webclientadapter.report.dto.CapacityReportRequest;

import java.time.LocalDate;
import java.util.List;

import static com.reactive.bootcamp.infrastructure.adapters.webclientadapter.report.dto.builder.CapacityReportRequestBuilder.aCapacityReportRequest;

public class BootcampReportRequestBuilder {

    private Long bootcampId = 1L;
    private String name = "Backend Java";
    private String description = "Reactive Java bootcamp";
    private LocalDate launchDate = LocalDate.of(2027, 2, 1);
    private Integer durationDays = 60;
    private List<CapacityReportRequest> capacities = List.of(aCapacityReportRequest().build());

    public static BootcampReportRequestBuilder aBootcampReportRequest() {
        return new BootcampReportRequestBuilder();
    }

    public BootcampReportRequestBuilder withBootcampId(Long bootcampId) {
        this.bootcampId = bootcampId;
        return this;
    }

    public BootcampReportRequestBuilder withName(String name) {
        this.name = name;
        return this;
    }

    public BootcampReportRequestBuilder withDescription(String description) {
        this.description = description;
        return this;
    }

    public BootcampReportRequestBuilder withLaunchDate(LocalDate launchDate) {
        this.launchDate = launchDate;
        return this;
    }

    public BootcampReportRequestBuilder withDurationDays(Integer durationDays) {
        this.durationDays = durationDays;
        return this;
    }

    public BootcampReportRequestBuilder withCapacities(List<CapacityReportRequest> capacities) {
        this.capacities = capacities;
        return this;
    }

    public BootcampReportRequest build() {
        return new BootcampReportRequest(bootcampId, name, description, launchDate, durationDays, capacities);
    }
}