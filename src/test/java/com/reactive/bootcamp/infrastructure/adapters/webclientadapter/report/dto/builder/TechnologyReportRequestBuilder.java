package com.reactive.bootcamp.infrastructure.adapters.webclientadapter.report.dto.builder;

import com.reactive.bootcamp.infrastructure.adapters.webclientadapter.report.dto.TechnologyReportRequest;

public class TechnologyReportRequestBuilder {

    private Long id = 1L;
    private String name = "Java";

    public static TechnologyReportRequestBuilder aTechnologyReportRequest() {
        return new TechnologyReportRequestBuilder();
    }

    public TechnologyReportRequestBuilder withId(Long id) {
        this.id = id;
        return this;
    }

    public TechnologyReportRequestBuilder withName(String name) {
        this.name = name;
        return this;
    }

    public TechnologyReportRequest build() {
        return new TechnologyReportRequest(id, name);
    }
}