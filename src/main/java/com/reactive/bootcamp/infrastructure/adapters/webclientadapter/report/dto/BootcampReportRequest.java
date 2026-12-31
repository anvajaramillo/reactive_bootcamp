package com.reactive.bootcamp.infrastructure.adapters.webclientadapter.report.dto;

import java.time.LocalDate;
import java.util.List;

public record BootcampReportRequest(Long bootcampId, String name, String description, LocalDate launchDate,
                                    Integer durationDays, List<CapacityReportRequest> capacities) {
}