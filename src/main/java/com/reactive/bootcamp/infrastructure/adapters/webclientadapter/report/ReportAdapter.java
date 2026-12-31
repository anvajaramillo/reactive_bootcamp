package com.reactive.bootcamp.infrastructure.adapters.webclientadapter.report;

import com.reactive.bootcamp.domain.model.BootcampDetail;
import com.reactive.bootcamp.domain.spi.ReportGateway;
import com.reactive.bootcamp.infrastructure.adapters.webclientadapter.report.mapper.BootcampReportMapper;
import io.github.resilience4j.reactor.retry.RetryOperator;
import io.github.resilience4j.retry.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

@Slf4j
@Component
@RequiredArgsConstructor
public class ReportAdapter implements ReportGateway {

    private static final String BOOTCAMP_REPORTS_PATH = "/reports/bootcamps";

    private final WebClient reportWebClient;
    private final Retry reportRetry;
    private final BootcampReportMapper bootcampReportMapper;

    @Override
    public void sendBootcampReport(Long bootcampId, Mono<BootcampDetail> bootcampDetail) {
        bootcampDetail
                .flatMap(this::postReport)
                .subscribeOn(Schedulers.boundedElastic())
                .subscribe(
                        response -> { },
                        error -> log.error("Report not sent for bootcamp {}", bootcampId, error));
    }

    private Mono<Void> postReport(BootcampDetail bootcampDetail) {
        return reportWebClient.post()
                .uri(BOOTCAMP_REPORTS_PATH)
                .bodyValue(bootcampReportMapper.toRequest(bootcampDetail))
                .retrieve()
                .toBodilessEntity()
                .then()
                .transformDeferred(RetryOperator.of(reportRetry));
    }
}