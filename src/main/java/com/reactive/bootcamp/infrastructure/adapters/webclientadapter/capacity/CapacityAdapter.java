package com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity;

import com.reactive.bootcamp.domain.enums.TechnicalMessage;
import com.reactive.bootcamp.domain.exceptions.BusinessException;
import com.reactive.bootcamp.domain.exceptions.TechnicalException;
import com.reactive.bootcamp.domain.model.BootcampCapacities;
import com.reactive.bootcamp.domain.spi.CapacityGateway;
import com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.config.CapacityProperties;
import com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.dto.BootcampCapacitiesResponse;
import com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.dto.CapacityBootcampRequest;
import com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.dto.CapacityBootcampsRequest;
import com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.dto.CapacityErrorResponse;
import com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.mapper.BootcampCapacitiesMapper;
import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.reactor.bulkhead.operator.BulkheadOperator;
import io.github.resilience4j.reactor.circuitbreaker.operator.CircuitBreakerOperator;
import io.github.resilience4j.reactor.retry.RetryOperator;
import io.github.resilience4j.retry.Retry;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.reactive.ClientHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.netty.http.client.HttpClientRequest;

import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
@RequiredArgsConstructor
public class CapacityAdapter implements CapacityGateway {

    private static final String CAPACITY_BOOTCAMPS_PATH = "/capacities/bootcamps";
    private static final String BOOTCAMP_PATH = CAPACITY_BOOTCAMPS_PATH + "/{bootcampId}";
    private static final String BOOTCAMP_IDS_PARAM = "bootcampIds";

    private final WebClient capacityWebClient;
    private final CircuitBreaker capacityCircuitBreaker;
    private final Bulkhead capacityBulkhead;
    private final Retry capacityRetry;
    private final BootcampCapacitiesMapper bootcampCapacitiesMapper;
    private final CapacityProperties capacityProperties;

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

    @Override
    public Flux<BootcampCapacities> findCapacitiesByBootcampIds(List<Long> bootcampIds) {
        return capacityWebClient.get()
                .uri(uriBuilder -> uriBuilder.path(CAPACITY_BOOTCAMPS_PATH)
                        .queryParam(BOOTCAMP_IDS_PARAM, joinIds(bootcampIds))
                        .build())
                .retrieve()
                .bodyToFlux(BootcampCapacitiesResponse.class)
                .map(bootcampCapacitiesMapper::toModel)
                .collectList()
                .transformDeferred(CircuitBreakerOperator.of(capacityCircuitBreaker))
                .transformDeferred(BulkheadOperator.of(capacityBulkhead))
                .transformDeferred(RetryOperator.of(capacityRetry))
                .onErrorMap(ex -> new TechnicalException(ex, TechnicalMessage.INTERNAL_ERROR))
                .flatMapIterable(Function.identity());
    }

    @Override
    public Mono<Void> deleteCapacitiesByBootcampId(Long bootcampId) {
        return capacityWebClient.delete()
                .uri(BOOTCAMP_PATH, bootcampId)
                .httpRequest(this::applyDeleteTimeout)
                .retrieve()
                .toBodilessEntity()
                .then()
                .transformDeferred(CircuitBreakerOperator.of(capacityCircuitBreaker))
                .transformDeferred(BulkheadOperator.of(capacityBulkhead))
                .onErrorMap(ex -> new TechnicalException(ex, TechnicalMessage.INTERNAL_ERROR));
    }

    private void applyDeleteTimeout(ClientHttpRequest request) {
        HttpClientRequest httpClientRequest = request.getNativeRequest();
        httpClientRequest.responseTimeout(capacityProperties.deleteTimeout());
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

    private String joinIds(List<Long> ids) {
        return ids.stream()
                .map(String::valueOf)
                .collect(Collectors.joining(","));
    }
}