package com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.dto.builder;

import com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.dto.CapacityErrorResponse;
import com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.dto.CapacityErrorResponse.ErrorDetail;

import java.util.List;

import static com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.dto.builder.ErrorDetailBuilder.anErrorDetail;

public class CapacityErrorResponseBuilder {

    private List<ErrorDetail> errors = List.of(anErrorDetail().build());

    public static CapacityErrorResponseBuilder aCapacityErrorResponse() {
        return new CapacityErrorResponseBuilder();
    }

    public CapacityErrorResponseBuilder withErrors(List<ErrorDetail> errors) {
        this.errors = errors;
        return this;
    }

    public CapacityErrorResponse build() {
        return new CapacityErrorResponse(errors);
    }
}