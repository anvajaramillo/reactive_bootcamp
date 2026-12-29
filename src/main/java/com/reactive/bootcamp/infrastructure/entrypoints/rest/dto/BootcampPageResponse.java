package com.reactive.bootcamp.infrastructure.entrypoints.rest.dto;

import java.util.List;

public record BootcampPageResponse(List<BootcampDetailResponse> content, int page, int size, long totalElements) {
}