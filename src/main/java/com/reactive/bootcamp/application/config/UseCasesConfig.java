package com.reactive.bootcamp.application.config;

import com.reactive.bootcamp.domain.api.BootcampServicePort;
import com.reactive.bootcamp.domain.spi.BootcampPersistencePort;
import com.reactive.bootcamp.domain.spi.CapacityGateway;
import com.reactive.bootcamp.domain.spi.ReportGateway;
import com.reactive.bootcamp.domain.usecase.BootcampUseCase;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class UseCasesConfig {

    @Bean
    public BootcampServicePort bootcampServicePort(BootcampPersistencePort bootcampPersistencePort,
                                                   CapacityGateway capacityGateway,
                                                   ReportGateway reportGateway) {
        return new BootcampUseCase(bootcampPersistencePort, capacityGateway, reportGateway);
    }
}