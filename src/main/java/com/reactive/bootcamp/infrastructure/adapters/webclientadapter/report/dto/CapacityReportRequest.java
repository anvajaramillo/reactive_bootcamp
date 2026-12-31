package com.reactive.bootcamp.infrastructure.adapters.webclientadapter.report.dto;

import java.util.List;

public record CapacityReportRequest(Long id, String name, List<TechnologyReportRequest> technologies) {
}