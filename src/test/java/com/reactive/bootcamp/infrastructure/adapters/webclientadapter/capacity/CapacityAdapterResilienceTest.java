package com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity;

import com.reactive.bootcamp.domain.exceptions.BusinessException;
import com.reactive.bootcamp.domain.exceptions.TechnicalException;
import com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.mapper.BootcampCapacitiesMapper;
import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.bulkhead.BulkheadConfig;
import io.github.resilience4j.bulkhead.BulkheadFullException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import tools.jackson.databind.json.JsonMapper;

import java.net.ConnectException;
import java.net.URI;
import java.time.Duration;
import java.util.List;

import static com.reactive.bootcamp.domain.model.builder.BootcampCapacitiesBuilder.aBootcampCapacities;
import static com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.config.CapacityResilienceConfig.CAPACITY_INSTANCE;
import static com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.config.builder.CapacityPropertiesBuilder.aCapacityProperties;
import static com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.dto.builder.BootcampCapacitiesResponseBuilder.aBootcampCapacitiesResponse;
import static com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.dto.builder.CapacityErrorResponseBuilder.aCapacityErrorResponse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CapacityAdapterResilienceTest {

    private static final JsonMapper JSON_MAPPER = new JsonMapper();
    private static final Long BOOTCAMP_ID = 1L;
    private static final List<Long> CAPACITY_IDS = List.of(4L, 6L);
    private static final List<Long> BOOTCAMP_IDS = List.of(BOOTCAMP_ID);
    private static final int MAX_CONCURRENT_CALLS = 1;
    private static final BulkheadConfig BULKHEAD_CONFIG = BulkheadConfig.custom()
            .maxConcurrentCalls(MAX_CONCURRENT_CALLS)
            .build();
    private static final int MINIMUM_CALLS = 5;
    private static final CircuitBreakerConfig CIRCUIT_BREAKER_CONFIG = CircuitBreakerConfig.custom()
            .minimumNumberOfCalls(MINIMUM_CALLS)
            .ignoreExceptions(BusinessException.class)
            .build();
    private static final int MAX_ATTEMPTS = 3;
    private static final RetryConfig RETRY_CONFIG = RetryConfig.custom()
            .maxAttempts(MAX_ATTEMPTS)
            .waitDuration(Duration.ofMillis(1))
            .retryExceptions(WebClientRequestException.class)
            .build();
    private static final WebClientRequestException CONNECTION_ERROR = new WebClientRequestException(
            new ConnectException("Connection refused"), HttpMethod.POST,
            URI.create("/capacities/bootcamps"), HttpHeaders.EMPTY);
    private static final String ERROR_BODY = JSON_MAPPER.writeValueAsString(aCapacityErrorResponse().build());
    private static final String CAPACITIES_BODY = JSON_MAPPER.writeValueAsString(
            List.of(aBootcampCapacitiesResponse().build()));

    @Mock
    private ExchangeFunction exchangeFunction;

    private CircuitBreaker circuitBreaker;
    private Bulkhead bulkhead;
    private CapacityAdapter capacityAdapter;

    @BeforeEach
    void setUp() {
        circuitBreaker = CircuitBreaker.of(CAPACITY_INSTANCE, CIRCUIT_BREAKER_CONFIG);
        bulkhead = Bulkhead.of(CAPACITY_INSTANCE, BULKHEAD_CONFIG);
        capacityAdapter = new CapacityAdapter(
                WebClient.builder().exchangeFunction(exchangeFunction).build(), circuitBreaker, bulkhead,
                Retry.of(CAPACITY_INSTANCE, RETRY_CONFIG), Mappers.getMapper(BootcampCapacitiesMapper.class),
                aCapacityProperties().build());
    }

    @Test
    void shouldRecordSuccessAndReleaseBulkheadWhenCapacityResponds() {
        mockCapacityResponse(HttpStatus.CREATED);

        StepVerifier.create(capacityAdapter.associateCapacities(BOOTCAMP_ID, CAPACITY_IDS))
                .verifyComplete();

        assertEquals(1, circuitBreaker.getMetrics().getNumberOfSuccessfulCalls());
        assertBulkheadIsReleased();
    }

    @Test
    void shouldRecordFailureAndReleaseBulkheadWhenCapacityFails() {
        mockCapacityResponse(HttpStatus.INTERNAL_SERVER_ERROR);

        assertCallsFail(1, TechnicalException.class);

        assertEquals(1, circuitBreaker.getMetrics().getNumberOfFailedCalls());
        assertBulkheadIsReleased();
    }

    @ParameterizedTest
    @EnumSource(value = HttpStatus.class, names = {"BAD_REQUEST", "CONFLICT"})
    void shouldKeepCircuitBreakerClosedWhenCapacityReturnsBusinessErrors(HttpStatus status) {
        mockCapacityResponse(status);

        assertCallsFail(MINIMUM_CALLS + 1, BusinessException.class);

        assertEquals(CircuitBreaker.State.CLOSED, circuitBreaker.getState());
        verify(exchangeFunction, times(MINIMUM_CALLS + 1)).exchange(any());
    }

    @Test
    void shouldOpenCircuitBreakerWhenCapacityKeepsFailing() {
        mockCapacityResponse(HttpStatus.INTERNAL_SERVER_ERROR);

        assertCallsFail(MINIMUM_CALLS + 1, TechnicalException.class);

        assertEquals(CircuitBreaker.State.OPEN, circuitBreaker.getState());
        verify(exchangeFunction, times(MINIMUM_CALLS)).exchange(any());
    }

    @Test
    void shouldNotCallCapacityWhenCircuitBreakerIsOpen() {
        circuitBreaker.transitionToOpenState();

        assertCallIsRejected(CallNotPermittedException.class);

        assertBulkheadIsReleased();
    }

    @Test
    void shouldNotCallCapacityWhenBulkheadIsFull() {
        bulkhead.acquirePermission();

        assertCallIsRejected(BulkheadFullException.class);

        assertEquals(0, circuitBreaker.getMetrics().getNumberOfFailedCalls());
    }

    @Test
    void shouldNotRetryWhenAssociatingCapacities() {
        when(exchangeFunction.exchange(any())).thenReturn(Mono.error(CONNECTION_ERROR));

        assertCallsFail(1, TechnicalException.class);

        verify(exchangeFunction, times(1)).exchange(any());
    }

    @Test
    void shouldRetryUntilCapacityIsAvailable() {
        when(exchangeFunction.exchange(any()))
                .thenReturn(Mono.error(CONNECTION_ERROR), Mono.error(CONNECTION_ERROR),
                        Mono.just(createResponse(HttpStatus.OK, CAPACITIES_BODY)));

        StepVerifier.create(capacityAdapter.findCapacitiesByBootcampIds(BOOTCAMP_IDS))
                .expectNext(aBootcampCapacities().build())
                .verifyComplete();

        verify(exchangeFunction, times(MAX_ATTEMPTS)).exchange(any());
    }

    @Test
    void shouldStopRetryingAfterMaxAttempts() {
        when(exchangeFunction.exchange(any())).thenReturn(Mono.error(CONNECTION_ERROR));

        assertCapacitiesCannotBeRead(WebClientRequestException.class);

        assertEquals(MAX_ATTEMPTS, circuitBreaker.getMetrics().getNumberOfFailedCalls());
        verify(exchangeFunction, times(MAX_ATTEMPTS)).exchange(any());
    }

    @Test
    void shouldNotRetryWhenCapacityRespondsWithError() {
        mockCapacityResponse(HttpStatus.INTERNAL_SERVER_ERROR);

        assertCapacitiesCannotBeRead(WebClientResponseException.InternalServerError.class);

        verify(exchangeFunction, times(1)).exchange(any());
    }

    @Test
    void shouldNotRetryWhenCircuitBreakerIsOpen() {
        circuitBreaker.transitionToOpenState();

        assertCapacitiesCannotBeRead(CallNotPermittedException.class);

        verifyNoInteractions(exchangeFunction);
    }

    @Test
    void shouldRecordSuccessAndReleaseBulkheadWhenCapacitiesAreDeleted() {
        when(exchangeFunction.exchange(any()))
                .thenReturn(Mono.just(ClientResponse.create(HttpStatus.NO_CONTENT).build()));

        StepVerifier.create(capacityAdapter.deleteCapacitiesByBootcampId(BOOTCAMP_ID))
                .verifyComplete();

        assertEquals(1, circuitBreaker.getMetrics().getNumberOfSuccessfulCalls());
        assertBulkheadIsReleased();
    }

    @Test
    void shouldNotRetryWhenDeletingCapacities() {
        when(exchangeFunction.exchange(any())).thenReturn(Mono.error(CONNECTION_ERROR));

        assertCapacitiesCannotBeDeleted(WebClientRequestException.class);

        assertEquals(1, circuitBreaker.getMetrics().getNumberOfFailedCalls());
        verify(exchangeFunction, times(1)).exchange(any());
        assertBulkheadIsReleased();
    }

    @Test
    void shouldNotDeleteCapacitiesWhenCircuitBreakerIsOpen() {
        circuitBreaker.transitionToOpenState();

        assertCapacitiesCannotBeDeleted(CallNotPermittedException.class);

        verifyNoInteractions(exchangeFunction);
    }

    @Test
    void shouldNotDeleteCapacitiesWhenBulkheadIsFull() {
        bulkhead.acquirePermission();

        assertCapacitiesCannotBeDeleted(BulkheadFullException.class);

        verifyNoInteractions(exchangeFunction);
    }

    private void mockCapacityResponse(HttpStatus status) {
        when(exchangeFunction.exchange(any()))
                .thenAnswer(invocation -> Mono.just(createResponse(status, ERROR_BODY)));
    }

    private ClientResponse createResponse(HttpStatus status, String body) {
        return ClientResponse.create(status)
                .header("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                .body(body)
                .build();
    }

    private void assertCapacitiesCannotBeRead(Class<? extends Throwable> expectedCause) {
        StepVerifier.create(capacityAdapter.findCapacitiesByBootcampIds(BOOTCAMP_IDS))
                .expectErrorSatisfies(error -> assertTechnicalException(error, expectedCause))
                .verify();
    }

    private void assertCapacitiesCannotBeDeleted(Class<? extends Throwable> expectedCause) {
        StepVerifier.create(capacityAdapter.deleteCapacitiesByBootcampId(BOOTCAMP_ID))
                .expectErrorSatisfies(error -> assertTechnicalException(error, expectedCause))
                .verify();
    }

    private void assertTechnicalException(Throwable error, Class<? extends Throwable> expectedCause) {
        assertInstanceOf(TechnicalException.class, error);
        assertInstanceOf(expectedCause, error.getCause());
    }

    private void assertCallsFail(int calls, Class<? extends Throwable> expectedError) {
        for (int call = 0; call < calls; call++) {
            StepVerifier.create(capacityAdapter.associateCapacities(BOOTCAMP_ID, CAPACITY_IDS))
                    .expectError(expectedError)
                    .verify();
        }
    }

    private void assertCallIsRejected(Class<? extends Throwable> expectedCause) {
        StepVerifier.create(capacityAdapter.associateCapacities(BOOTCAMP_ID, CAPACITY_IDS))
                .expectErrorSatisfies(error -> assertTechnicalException(error, expectedCause))
                .verify();

        verifyNoInteractions(exchangeFunction);
    }

    private void assertBulkheadIsReleased() {
        assertEquals(MAX_CONCURRENT_CALLS, bulkhead.getMetrics().getAvailableConcurrentCalls());
    }
}