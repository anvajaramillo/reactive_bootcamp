package com.reactive.bootcamp.domain.usecase;

import com.reactive.bootcamp.domain.api.BootcampServicePort;
import com.reactive.bootcamp.domain.enums.BootcampSortField;
import com.reactive.bootcamp.domain.enums.SortDirection;
import com.reactive.bootcamp.domain.enums.TechnicalMessage;
import com.reactive.bootcamp.domain.exceptions.BusinessException;
import com.reactive.bootcamp.domain.model.Bootcamp;
import com.reactive.bootcamp.domain.model.BootcampCapacities;
import com.reactive.bootcamp.domain.model.BootcampDetail;
import com.reactive.bootcamp.domain.model.Capacity;
import com.reactive.bootcamp.domain.model.PageModel;
import com.reactive.bootcamp.domain.spi.BootcampPersistencePort;
import com.reactive.bootcamp.domain.spi.CapacityGateway;
import com.reactive.bootcamp.domain.spi.ReportGateway;
import lombok.RequiredArgsConstructor;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.reactive.bootcamp.domain.model.Bootcamp.aBootcamp;
import static com.reactive.bootcamp.domain.model.BootcampDetail.aBootcampDetail;
import static com.reactive.bootcamp.domain.model.PageModel.aPageModel;

@RequiredArgsConstructor
public class BootcampUseCase implements BootcampServicePort {

    private static final String BOOTCAMP_ID_PARAM = "id";
    private static final String BOOTCAMP_NOT_FOUND = "Bootcamp not found";

    private final BootcampPersistencePort bootcampPersistencePort;
    private final CapacityGateway capacityGateway;
    private final ReportGateway reportGateway;

    @Override
    public Mono<Bootcamp> registerBootcamp(Bootcamp bootcamp) {
        return bootcampPersistencePort.save(bootcamp)
                .flatMap(savedBootcamp -> associateCapacities(savedBootcamp, bootcamp.capacityIds()))
                .flatMap(this::sendReport);
    }

    @Override
    public Mono<PageModel<BootcampDetail>> listBootcamps(int page, int size, BootcampSortField sortBy,
                                                         SortDirection direction) {
        return bootcampPersistencePort.findPage(page, size, sortBy, direction)
                .flatMap(bootcamps -> addCapacities(bootcamps.content())
                        .map(details -> aPageModel(bootcamps, details)));
    }

    @Override
    public Mono<Void> deleteBootcamp(Long bootcampId) {
        return bootcampPersistencePort.findById(bootcampId)
                .switchIfEmpty(Mono.error(() -> new BusinessException(
                        TechnicalMessage.NOT_FOUND, BOOTCAMP_NOT_FOUND, BOOTCAMP_ID_PARAM)))
                .flatMap(bootcamp -> capacityGateway.deleteCapacitiesByBootcampId(bootcamp.id()))
                .then(Mono.defer(() -> bootcampPersistencePort.deleteById(bootcampId)));
    }

    @Override
    public Flux<Bootcamp> findBootcampsByIds(Set<Long> bootcampIds) {
        return bootcampPersistencePort.findByIds(bootcampIds);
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

    private Mono<List<BootcampDetail>> addCapacities(List<Bootcamp> bootcamps) {
        if (bootcamps.isEmpty()) {
            return Mono.just(List.of());
        }

        return capacityGateway.findCapacitiesByBootcampIds(bootcamps.stream().map(Bootcamp::id).toList())
                .collectMap(BootcampCapacities::bootcampId, BootcampCapacities::capacities)
                .map(capacitiesByBootcamp -> toDetails(bootcamps, capacitiesByBootcamp));
    }

    private List<BootcampDetail> toDetails(List<Bootcamp> bootcamps, Map<Long, List<Capacity>> capacitiesByBootcamp) {
        return bootcamps.stream()
                .map(bootcamp -> aBootcampDetail(
                        bootcamp, capacitiesByBootcamp.getOrDefault(bootcamp.id(), List.of())))
                .toList();
    }

    private Mono<Bootcamp> sendReport(Bootcamp bootcamp) {
        return Mono.fromRunnable(() -> reportGateway.sendBootcampReport(bootcamp.id(), findDetail(bootcamp)))
                .onErrorComplete()
                .thenReturn(bootcamp);
    }

    private Mono<BootcampDetail> findDetail(Bootcamp bootcamp) {
        return Mono.defer(() -> addCapacities(List.of(bootcamp)))
                .map(List::getFirst);
    }
}