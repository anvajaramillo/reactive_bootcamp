package com.reactive.bootcamp.domain.spi;

import com.reactive.bootcamp.domain.model.BootcampDetail;
import reactor.core.publisher.Mono;

public interface ReportGateway {
    void sendBootcampReport(Long bootcampId, Mono<BootcampDetail> bootcampDetail);
}