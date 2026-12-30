package com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity;

import com.reactive.bootcamp.domain.enums.TechnicalMessage;
import com.reactive.bootcamp.domain.exceptions.BusinessException;
import com.reactive.bootcamp.domain.exceptions.TechnicalException;
import com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.config.CapacityProperties;
import com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.mapper.BootcampCapacitiesMapper;
import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.mapstruct.factory.Mappers;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.reactive.ClientHttpRequest;
import org.springframework.mock.http.client.reactive.MockClientHttpRequest;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import org.springframework.web.reactive.function.client.ExchangeStrategies;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.netty.http.client.HttpClientRequest;
import reactor.test.StepVerifier;
import tools.jackson.databind.json.JsonMapper;

import java.net.ConnectException;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;

import static com.reactive.bootcamp.domain.model.builder.BootcampCapacitiesBuilder.aBootcampCapacities;
import static com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.config.CapacityResilienceConfig.CAPACITY_INSTANCE;
import static com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.config.builder.CapacityPropertiesBuilder.aCapacityProperties;
import static com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.dto.builder.BootcampCapacitiesResponseBuilder.aBootcampCapacitiesResponse;
import static com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.dto.builder.CapacityBootcampRequestBuilder.aCapacityBootcampRequest;
import static com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.dto.builder.CapacityBootcampsRequestBuilder.aCapacityBootcampsRequest;
import static com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.dto.builder.CapacityErrorResponseBuilder.aCapacityErrorResponse;
import static com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.dto.builder.ErrorDetailBuilder.anErrorDetail;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CapacityAdapterTest {

    private static final JsonMapper JSON_MAPPER = new JsonMapper();
    private static final Long BOOTCAMP_ID = 1L;
    private static final List<Long> CAPACITY_IDS = List.of(4L, 6L);
    private static final String EXPECTED_BODY = JSON_MAPPER.writeValueAsString(aCapacityBootcampsRequest()
            .withCapacityBootcamps(List.of(
                    aCapacityBootcampRequest().withCapacityId(4L).build(),
                    aCapacityBootcampRequest().withCapacityId(6L).build()))
            .build());
    private static final Long OTHER_BOOTCAMP_ID = 2L;
    private static final List<Long> BOOTCAMP_IDS = List.of(BOOTCAMP_ID, OTHER_BOOTCAMP_ID);
    private static final String CAPACITIES_BODY = JSON_MAPPER.writeValueAsString(List.of(
            aBootcampCapacitiesResponse().build(),
            aBootcampCapacitiesResponse().withBootcampId(OTHER_BOOTCAMP_ID).build()));
    private static final RetryConfig SINGLE_ATTEMPT = RetryConfig.custom().maxAttempts(1).build();
    private static final CapacityProperties CAPACITY_PROPERTIES = aCapacityProperties().build();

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

    @Test
    void shouldReturnCapacitiesOfAllBootcampsInOneRequest() {
        AtomicReference<ClientRequest> sentRequest = new AtomicReference<>();
        CapacityAdapter capacityAdapter = createAdapter(request -> {
            sentRequest.set(request);
            return Mono.just(createJsonResponse(HttpStatus.OK, CAPACITIES_BODY));
        });

        StepVerifier.create(capacityAdapter.findCapacitiesByBootcampIds(BOOTCAMP_IDS))
                .expectNext(aBootcampCapacities().build())
                .expectNext(aBootcampCapacities().withBootcampId(OTHER_BOOTCAMP_ID).build())
                .verifyComplete();

        assertEquals(HttpMethod.GET, sentRequest.get().method());
        assertEquals("/capacities/bootcamps", sentRequest.get().url().getPath());
        assertEquals("bootcampIds=1,2", sentRequest.get().url().getQuery());
    }

    @ParameterizedTest
    @EnumSource(value = HttpStatus.class, names = {"BAD_REQUEST", "INTERNAL_SERVER_ERROR"})
    void shouldReturnTechnicalExceptionWhenCapacitiesCannotBeRead(HttpStatus status) {
        CapacityAdapter capacityAdapter = createAdapter(
                request -> Mono.just(ClientResponse.create(status).build()));

        StepVerifier.create(capacityAdapter.findCapacitiesByBootcampIds(BOOTCAMP_IDS))
                .expectErrorSatisfies(this::assertTechnicalException)
                .verify();
    }

    @Test
    void shouldDeleteCapacitiesOfBootcamp() {
        AtomicReference<ClientRequest> sentRequest = new AtomicReference<>();
        CapacityAdapter capacityAdapter = createAdapter(request -> {
            sentRequest.set(request);
            return Mono.just(ClientResponse.create(HttpStatus.NO_CONTENT).build());
        });

        StepVerifier.create(capacityAdapter.deleteCapacitiesByBootcampId(BOOTCAMP_ID))
                .verifyComplete();

        assertEquals(HttpMethod.DELETE, sentRequest.get().method());
        assertEquals("/capacities/bootcamps/1", sentRequest.get().url().getPath());
        assertDeleteTimeoutIsApplied(sentRequest.get());
    }

    @ParameterizedTest
    @EnumSource(value = HttpStatus.class, names = {"BAD_REQUEST", "INTERNAL_SERVER_ERROR"})
    void shouldReturnTechnicalExceptionWhenCapacitiesCannotBeDeleted(HttpStatus status) {
        CapacityAdapter capacityAdapter = createAdapter(
                request -> Mono.just(ClientResponse.create(status).build()));

        StepVerifier.create(capacityAdapter.deleteCapacitiesByBootcampId(BOOTCAMP_ID))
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
                CircuitBreaker.ofDefaults(CAPACITY_INSTANCE), Bulkhead.ofDefaults(CAPACITY_INSTANCE),
                Retry.of(CAPACITY_INSTANCE, SINGLE_ATTEMPT), Mappers.getMapper(BootcampCapacitiesMapper.class),
                CAPACITY_PROPERTIES);
    }

    private ClientResponse createErrorResponse(HttpStatus status, String param, String message) {
        return createJsonResponse(status, JSON_MAPPER.writeValueAsString(aCapacityErrorResponse()
                .withErrors(List.of(anErrorDetail().withParam(param).withMessage(message).build()))
                .build()));
    }

    private ClientResponse createJsonResponse(HttpStatus status, String body) {
        return ClientResponse.create(status)
                .header("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                .body(body)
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

    private void assertDeleteTimeoutIsApplied(ClientRequest request) {
        ClientHttpRequest httpRequest = mock(ClientHttpRequest.class);
        HttpClientRequest nativeRequest = mock(HttpClientRequest.class);
        when(httpRequest.getNativeRequest()).thenReturn(nativeRequest);

        request.httpRequest().accept(httpRequest);

        verify(nativeRequest, times(1)).responseTimeout(CAPACITY_PROPERTIES.deleteTimeout());
    }
}