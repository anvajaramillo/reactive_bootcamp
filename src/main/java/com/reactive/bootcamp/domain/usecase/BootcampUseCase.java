package com.reactive.bootcamp.domain.usecase;

import com.reactive.bootcamp.domain.api.BootcampServicePort;
import com.reactive.bootcamp.domain.model.Bootcamp;
import com.reactive.bootcamp.domain.spi.BootcampPersistencePort;
import com.reactive.bootcamp.domain.spi.CapacityGateway;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Mono;

import java.util.List;

import static com.reactive.bootcamp.domain.model.Bootcamp.aBootcamp;

@RequiredArgsConstructor
public class BootcampUseCase implements BootcampServicePort {

    private final BootcampPersistencePort bootcampPersistencePort;
    private final CapacityGateway capacityGateway;

    @Override
    public Mono<Bootcamp> registerBootcamp(Bootcamp bootcamp) {
        return bootcampPersistencePort.save(bootcamp)
                .flatMap(savedBootcamp -> associateCapacities(savedBootcamp, bootcamp.capacityIds()));
    }

    private Mono<Bootcamp> associateCapacities(Bootcamp savedBootcamp, List<Long> capacityIds) {
        return capacityGateway.associateCapacities(savedBootcamp.id(), capacityIds)
                .onErrorResume(error -> undoRegistration(savedBootcamp.id(), error))
                .thenReturn(aBootcamp(savedBootcamp, capacityIds));
    }

    private Mono<Void> undoRegistration(Long bootcampId, Throwable error) {
        return bootcampPersistencePort.deleteById(bootcampId)
                .onErrorComplete()
                .then(Mono.error(error));
    }
}