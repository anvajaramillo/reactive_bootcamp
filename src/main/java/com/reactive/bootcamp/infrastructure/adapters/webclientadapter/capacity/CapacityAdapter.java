package com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity;

import com.reactive.bootcamp.domain.enums.TechnicalMessage;
import com.reactive.bootcamp.domain.exceptions.BusinessException;
import com.reactive.bootcamp.domain.exceptions.TechnicalException;
import com.reactive.bootcamp.domain.spi.CapacityGateway;
import com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.dto.CapacityBootcampRequest;
import com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.dto.CapacityBootcampsRequest;
import com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.dto.CapacityErrorResponse;
import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.reactor.bulkhead.operator.BulkheadOperator;
import io.github.resilience4j.reactor.circuitbreaker.operator.CircuitBreakerOperator;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.List;

@Component
@RequiredArgsConstructor
public class CapacityAdapter implements CapacityGateway {

    private static final String CAPACITY_BOOTCAMPS_PATH = "/capacities/bootcamps";

    private final WebClient capacityWebClient;
    private final CircuitBreaker capacityCircuitBreaker;
    private final Bulkhead capacityBulkhead;

    @Override
    public Mono<Void> associateCapacities(Long bootcampId, List<Long> capacityIds) {
        return capacityWebClient.post()
                .uri(CAPACITY_BOOTCAMPS_PATH)
                .bodyValue(buildRequest(bootcampId, capacityIds))
                .retrieve()
                .onStatus(HttpStatus.BAD_REQUEST::equals,
                        response -> toBusinessException(response, TechnicalMessage.INVALID_PARAMETERS))
                .onStatus(HttpStatus.CONFLICT::equals,
                        response -> toBusinessException(response, TechnicalMessage.ALREADY_EXISTS))
                .toBodilessEntity()
                .then()
                .transformDeferred(CircuitBreakerOperator.of(capacityCircuitBreaker))
                .transformDeferred(BulkheadOperator.of(capacityBulkhead))
                .onErrorMap(ex -> !(ex instanceof BusinessException), ex -> new TechnicalException(
                        ex, TechnicalMessage.INTERNAL_ERROR));
    }

    private CapacityBootcampsRequest buildRequest(Long bootcampId, List<Long> capacityIds) {
        return new CapacityBootcampsRequest(capacityIds.stream()
                .map(capacityId -> new CapacityBootcampRequest(capacityId, bootcampId))
                .toList());
    }

    private Mono<Throwable> toBusinessException(ClientResponse response, TechnicalMessage technicalMessage) {
        return response.bodyToMono(CapacityErrorResponse.class)
                .map(body -> body.errors().getFirst())
                .map(error -> new BusinessException(technicalMessage, error.message(), error.param()));
    }
}