package com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity;

import com.reactive.bootcamp.domain.exceptions.BusinessException;
import com.reactive.bootcamp.domain.exceptions.TechnicalException;
import io.github.resilience4j.bulkhead.Bulkhead;
import io.github.resilience4j.bulkhead.BulkheadConfig;
import io.github.resilience4j.bulkhead.BulkheadFullException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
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
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;
import tools.jackson.databind.json.JsonMapper;

import java.net.ConnectException;
import java.net.URI;
import java.util.List;

import static com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.config.CapacityResilienceConfig.CAPACITY_INSTANCE;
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

    private static final Long BOOTCAMP_ID = 1L;
    private static final List<Long> CAPACITY_IDS = List.of(4L, 6L);
    private static final int MAX_CONCURRENT_CALLS = 1;
    private static final BulkheadConfig BULKHEAD_CONFIG = BulkheadConfig.custom()
            .maxConcurrentCalls(MAX_CONCURRENT_CALLS)
            .build();
    private static final int MINIMUM_CALLS = 5;
    private static final CircuitBreakerConfig CIRCUIT_BREAKER_CONFIG = CircuitBreakerConfig.custom()
            .minimumNumberOfCalls(MINIMUM_CALLS)
            .ignoreExceptions(BusinessException.class)
            .build();
    private static final WebClientRequestException CONNECTION_ERROR = new WebClientRequestException(
            new ConnectException("Connection refused"), HttpMethod.POST,
            URI.create("/capacities/bootcamps"), HttpHeaders.EMPTY);
    private static final String ERROR_BODY = new JsonMapper().writeValueAsString(aCapacityErrorResponse().build());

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
                WebClient.builder().exchangeFunction(exchangeFunction).build(), circuitBreaker, bulkhead);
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

    private void mockCapacityResponse(HttpStatus status) {
        when(exchangeFunction.exchange(any())).thenAnswer(invocation -> Mono.just(ClientResponse.create(status)
                .header("Content-Type", MediaType.APPLICATION_JSON_VALUE)
                .body(ERROR_BODY)
                .build()));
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
                .expectErrorSatisfies(error -> {
                    assertInstanceOf(TechnicalException.class, error);
                    assertInstanceOf(expectedCause, error.getCause());
                })
                .verify();

        verifyNoInteractions(exchangeFunction);
    }

    private void assertBulkheadIsReleased() {
        assertEquals(MAX_CONCURRENT_CALLS, bulkhead.getMetrics().getAvailableConcurrentCalls());
    }
}