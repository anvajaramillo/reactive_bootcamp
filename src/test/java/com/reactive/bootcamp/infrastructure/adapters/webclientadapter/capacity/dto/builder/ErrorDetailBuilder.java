package com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.dto.builder;

import com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.dto.CapacityErrorResponse.ErrorDetail;

public class ErrorDetailBuilder {

    private String param = "capacityId";
    private String message = "One or more capacities do not exist";

    public static ErrorDetailBuilder anErrorDetail() {
        return new ErrorDetailBuilder();
    }

    public ErrorDetailBuilder withParam(String param) {
        this.param = param;
        return this;
    }

    public ErrorDetailBuilder withMessage(String message) {
        this.message = message;
        return this;
    }

    public ErrorDetail build() {
        return new ErrorDetail(param, message);
    }
}