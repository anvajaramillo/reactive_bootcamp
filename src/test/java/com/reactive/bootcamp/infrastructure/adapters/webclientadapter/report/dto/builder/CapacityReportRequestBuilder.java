package com.reactive.bootcamp.infrastructure.adapters.webclientadapter.report.dto.builder;

import com.reactive.bootcamp.infrastructure.adapters.webclientadapter.report.dto.CapacityReportRequest;
import com.reactive.bootcamp.infrastructure.adapters.webclientadapter.report.dto.TechnologyReportRequest;

import java.util.List;

import static com.reactive.bootcamp.infrastructure.adapters.webclientadapter.report.dto.builder.TechnologyReportRequestBuilder.aTechnologyReportRequest;

public class CapacityReportRequestBuilder {

    private Long id = 1L;
    private String name = "Backend";
    private List<TechnologyReportRequest> technologies = List.of(aTechnologyReportRequest().build());

    public static CapacityReportRequestBuilder aCapacityReportRequest() {
        return new CapacityReportRequestBuilder();
    }

    public CapacityReportRequestBuilder withId(Long id) {
        this.id = id;
        return this;
    }

    public CapacityReportRequestBuilder withName(String name) {
        this.name = name;
        return this;
    }

    public CapacityReportRequestBuilder withTechnologies(List<TechnologyReportRequest> technologies) {
        this.technologies = technologies;
        return this;
    }

    public CapacityReportRequest build() {
        return new CapacityReportRequest(id, name, technologies);
    }
}