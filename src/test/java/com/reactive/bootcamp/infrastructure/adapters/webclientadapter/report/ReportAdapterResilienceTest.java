package com.reactive.bootcamp.infrastructure.adapters.webclientadapter.report;

import com.reactive.bootcamp.domain.model.BootcampDetail;
import com.reactive.bootcamp.infrastructure.adapters.webclientadapter.report.mapper.BootcampReportMapper;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import reactor.core.publisher.Mono;

import java.net.ConnectException;
import java.net.URI;
import java.time.Duration;

import static com.reactive.bootcamp.domain.model.builder.BootcampDetailBuilder.aBootcampDetail;
import static com.reactive.bootcamp.infrastructure.adapters.webclientadapter.report.config.ReportResilienceConfig.REPORT_INSTANCE;
import static org.awaitility.Awaitility.await;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith({MockitoExtension.class, OutputCaptureExtension.class})
class ReportAdapterResilienceTest {

    private static final Long BOOTCAMP_ID = 1L;
    private static final BootcampDetail BOOTCAMP_DETAIL = aBootcampDetail().build();
    private static final String REPORT_NOT_SENT = "Report not sent for bootcamp 1";
    private static final int MAX_ATTEMPTS = 3;
    private static final RetryConfig RETRY_CONFIG = RetryConfig.custom()
            .maxAttempts(MAX_ATTEMPTS)
            .waitDuration(Duration.ofMillis(1))
            .retryExceptions(WebClientRequestException.class)
            .build();
    private static final WebClientRequestException CONNECTION_ERROR = new WebClientRequestException(
            new ConnectException("Connection refused"), HttpMethod.POST,
            URI.create("/reports/bootcamps"), HttpHeaders.EMPTY);

    @Mock
    private ExchangeFunction exchangeFunction;

    private Retry retry;
    private ReportAdapter reportAdapter;

    @BeforeEach
    void setUp() {
        retry = Retry.of(REPORT_INSTANCE, RETRY_CONFIG);
        reportAdapter = new ReportAdapter(WebClient.builder().exchangeFunction(exchangeFunction).build(),
                retry, Mappers.getMapper(BootcampReportMapper.class));
    }

    @Test
    void shouldRetryUntilReportIsAvailable(CapturedOutput output) {
        when(exchangeFunction.exchange(any()))
                .thenReturn(Mono.error(CONNECTION_ERROR), Mono.error(CONNECTION_ERROR),
                        Mono.just(ClientResponse.create(HttpStatus.CREATED).build()));

        reportAdapter.sendBootcampReport(BOOTCAMP_ID, Mono.just(BOOTCAMP_DETAIL));

        await().until(() -> retry.getMetrics().getNumberOfSuccessfulCallsWithRetryAttempt() == 1);
        verify(exchangeFunction, times(MAX_ATTEMPTS)).exchange(any());
        assertFalse(output.getOut().contains(REPORT_NOT_SENT));
    }

    @Test
    void shouldStopRetryingAfterMaxAttempts(CapturedOutput output) {
        when(exchangeFunction.exchange(any())).thenReturn(Mono.error(CONNECTION_ERROR));

        assertReportIsNotSent(output);

        assertEquals(1, retry.getMetrics().getNumberOfFailedCallsWithRetryAttempt());
        verify(exchangeFunction, times(MAX_ATTEMPTS)).exchange(any());
    }

    @Test
    void shouldNotRetryWhenReportRespondsWithError(CapturedOutput output) {
        when(exchangeFunction.exchange(any()))
                .thenReturn(Mono.just(ClientResponse.create(HttpStatus.INTERNAL_SERVER_ERROR).build()));

        assertReportIsNotSent(output);

        verify(exchangeFunction, times(1)).exchange(any());
    }

    private void assertReportIsNotSent(CapturedOutput output) {
        reportAdapter.sendBootcampReport(BOOTCAMP_ID, Mono.just(BOOTCAMP_DETAIL));

        await().until(() -> output.getOut().contains(REPORT_NOT_SENT));
    }
}