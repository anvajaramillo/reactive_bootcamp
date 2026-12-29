package com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.dto;

import java.util.List;

public record CapacityErrorResponse(List<ErrorDetail> errors) {

    public record ErrorDetail(String param, String message) {
    }
}