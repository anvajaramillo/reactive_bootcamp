package com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity;

import com.reactive.bootcamp.domain.enums.TechnicalMessage;
import com.reactive.bootcamp.domain.exceptions.BusinessException;
import com.reactive.bootcamp.domain.exceptions.TechnicalException;
import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.http.client.reactive.MockClientHttpRequest;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import org.springframework.web.reactive.function.client.ExchangeStrategies;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import tools.jackson.databind.json.JsonMapper;

import java.net.ConnectException;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

import static com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.config.CapacityResilienceConfig.CAPACITY_INSTANCE;
import static com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.dto.builder.CapacityBootcampRequestBuilder.aCapacityBootcampRequest;
import static com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.dto.builder.CapacityBootcampsRequestBuilder.aCapacityBootcampsRequest;
import static com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.dto.builder.CapacityErrorResponseBuilder.aCapacityErrorResponse;
import static com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.dto.builder.ErrorDetailBuilder.anErrorDetail;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class CapacityAdapterTest {

    private static final JsonMapper JSON_MAPPER = new JsonMapper();
    private static final Long BOOTCAMP_ID = 1L;
    private static final List<Long> CAPACITY_IDS = List.of(4L, 6L);
    private static final String EXPECTED_BODY = JSON_MAPPER.writeValueAsString(aCapacityBootcampsRequest()
            .withCapacityBootcamps(List.of(
                    aCapacityBootcampRequest().withCapacityId(4L).build(),
                    aCapacityBootcampRequest().withCapacityId(6L).build()))
            .build());

    @Test
    void shouldSendAllCapacitiesInOneRequest() {
        AtomicReference<ClientRequest> sentRequest = new AtomicReference<>();
        CapacityAdapter capacityAdapter = createAdapter(request -> {
            sentRequest.set(request);
            return Mono.just(ClientResponse.create(HttpStatus.CREATED).build());
        });

        StepVerifier.create(capacityAdapter.associateCapacities(BOOTCAMP_ID, CAPACITY_IDS))
                .verifyComplete();

        assertEquals(HttpMethod.POST, sentRequest.get().method());
        assertEquals("/capacities/bootcamps", sentRequest.get().url().getPath());
        StepVerifier.create(readBody(sentRequest.get()))
                .expectNext(EXPECTED_BODY)
                .verifyComplete();
    }

    @ParameterizedTest(name = "{0}: {3}")
    @MethodSource("capacityErrors")
    void shouldReturnBusinessExceptionWithCapacityMessage(HttpStatus status, TechnicalMessage technicalMessage,
                                                          String param, String message) {
        CapacityAdapter capacityAdapter = createAdapter(
                request -> Mono.just(createErrorResponse(status, param, message)));

        StepVerifier.create(capacityAdapter.associateCapacities(BOOTCAMP_ID, CAPACITY_IDS))
                .expectErrorSatisfies(error -> {
                    BusinessException exception = assertInstanceOf(BusinessException.class, error);
                    assertEquals(technicalMessage, exception.getTechnicalMessage());
                    assertEquals(message, exception.getMessage());
                    assertEquals(param, exception.getParam());
                })
                .verify();
    }

    @Test
    void shouldReturnTechnicalExceptionWhenCapacityFails() {
        CapacityAdapter capacityAdapter = createAdapter(
                request -> Mono.just(ClientResponse.create(HttpStatus.INTERNAL_SERVER_ERROR).build()));

        StepVerifier.create(capacityAdapter.associateCapacities(BOOTCAMP_ID, CAPACITY_IDS))
                .expectErrorSatisfies(this::assertTechnicalException)
                .verify();
    }

    @Test
    void shouldReturnTechnicalExceptionWhenCapacityIsUnavailable() {
        CapacityAdapter capacityAdapter = createAdapter(
                request -> Mono.error(new ConnectException("Connection refused")));

        StepVerifier.create(capacityAdapter.associateCapacities(BOOTCAMP_ID, CAPACITY_IDS))
                .expectErrorSatisfies(this::assertTechnicalException)
                .verify();
    }

    private static Stream<Arguments> capacityErrors() {
        return Stream.of(
                arguments(HttpStatus.BAD_REQUEST, TechnicalMessage.INVALID_PARAMETERS,
                        "capacityBootcamps", "Each bootcamp must have between 1 and 4 capacities"),
                arguments(HttpStatus.BAD_REQUEST, TechnicalMessage.INVALID_PARAMETERS,
                        "capacityBootcamps", "A bootcamp must not have repeated capacities"),
                arguments(HttpStatus.BAD_REQUEST, TechnicalMessage.INVALID_PARAMETERS,
                        "capacityId", "One or more capacities do not exist"),
                arguments(HttpStatus.CONFLICT, TechnicalMessage.ALREADY_EXISTS,
                        "capacityId", "Capacity is already associated with the bootcamp"));
    }

    private CapacityAdapter createAdapter(ExchangeFunction exchangeFunction) {
        return new CapacityAdapter(WebClient.builder().exchangeFunction(exchangeFunction).build(),
                CircuitBreaker.ofDefaults(CAPACITY_INSTANCE), Bulkhead.ofDefaults(CAPACITY_INSTANCE));
    }

    private ClientResponse createErrorResponse(HttpStatus status, String param, String message) {
        return ClientResponse.create(status)
                .header("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                .body(JSON_MAPPER.writeValueAsString(aCapacityErrorResponse()
                        .withErrors(List.of(anErrorDetail().withParam(param).withMessage(message).build()))
                        .build()))
                .build();
    }

    private Mono<String> readBody(ClientRequest request) {
        MockClientHttpRequest httpRequest = new MockClientHttpRequest(request.method(), request.url());
        return request.writeTo(httpRequest, ExchangeStrategies.withDefaults())
                .then(Mono.defer(httpRequest::getBodyAsString));
    }

    private void assertTechnicalException(Throwable error) {
        TechnicalException exception = assertInstanceOf(TechnicalException.class, error);
        assertEquals(TechnicalMessage.INTERNAL_ERROR, exception.getTechnicalMessage());
    }
}