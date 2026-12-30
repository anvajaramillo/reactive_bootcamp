package com.reactive.bootcamp.infrastructure.adapters.persistenceadapter;

import com.reactive.bootcamp.domain.enums.BootcampSortField;
import com.reactive.bootcamp.domain.enums.SortDirection;
import com.reactive.bootcamp.domain.enums.TechnicalMessage;
import com.reactive.bootcamp.domain.exceptions.BusinessException;
import com.reactive.bootcamp.domain.exceptions.TechnicalException;
import com.reactive.bootcamp.domain.model.Bootcamp;
import com.reactive.bootcamp.domain.model.PageModel;
import com.reactive.bootcamp.domain.spi.BootcampPersistencePort;
import com.reactive.bootcamp.infrastructure.adapters.persistenceadapter.entity.BootcampEntity;
import com.reactive.bootcamp.infrastructure.adapters.persistenceadapter.mapper.BootcampEntityMapper;
import com.reactive.bootcamp.infrastructure.adapters.persistenceadapter.repository.BootcampRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Example;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.Set;

@Slf4j
@Component
@RequiredArgsConstructor
public class BootcampPersistenceAdapter implements BootcampPersistencePort {

    private static final String NAME_PARAM = "name";
    private static final String NAME_ALREADY_EXISTS = "Bootcamp name already exists";
    private static final String ID_PROPERTY = "id";
    private static final String NAME_PROPERTY = "name";
    private static final String CAPACITY_COUNT_PROPERTY = "capacityCount";

    private final BootcampRepository bootcampRepository;
    private final BootcampEntityMapper bootcampEntityMapper;

    @Override
    public Mono<Bootcamp> save(Bootcamp bootcamp) {
        return bootcampRepository.save(bootcampEntityMapper.toEntity(bootcamp))
                .map(bootcampEntityMapper::toModel)
                .onErrorMap(DuplicateKeyException.class, ex -> new BusinessException(
                        TechnicalMessage.ALREADY_EXISTS, NAME_ALREADY_EXISTS, NAME_PARAM))
                .onErrorMap(DataAccessException.class, ex -> new TechnicalException(
                        ex, TechnicalMessage.INTERNAL_ERROR));
    }

    @Override
    public Mono<Bootcamp> findById(Long id) {
        return bootcampRepository.findById(id)
                .map(bootcampEntityMapper::toModel)
                .onErrorMap(DataAccessException.class, ex -> new TechnicalException(
                        ex, TechnicalMessage.INTERNAL_ERROR));
    }

    @Override
    public Flux<Bootcamp> findByIds(Set<Long> ids) {
        return bootcampRepository.findAllById(ids)
                .map(bootcampEntityMapper::toModel)
                .onErrorMap(DataAccessException.class, ex -> new TechnicalException(
                        ex, TechnicalMessage.INTERNAL_ERROR));
    }

    @Override
    public Mono<Void> deleteById(Long id) {
        return bootcampRepository.deleteById(id)
                .doOnError(ex -> log.error("Error deleting bootcamp with id: {}", id, ex))
                .onErrorMap(DataAccessException.class, ex -> new TechnicalException(
                        ex, TechnicalMessage.INTERNAL_ERROR));
    }

    @Override
    public Mono<PageModel<Bootcamp>> findPage(int page, int size, BootcampSortField sortBy,
                                              SortDirection direction) {
        PageRequest pageRequest = PageRequest.of(page, size, buildSort(sortBy, direction));

        return bootcampRepository.findBy(Example.of(new BootcampEntity()), query -> query.page(pageRequest))
                .map(entities -> new PageModel<>(
                        entities.map(bootcampEntityMapper::toModel).getContent(),
                        page, size, entities.getTotalElements()))
                .onErrorMap(DataAccessException.class, ex -> new TechnicalException(
                        ex, TechnicalMessage.INTERNAL_ERROR));
    }

    private Sort buildSort(BootcampSortField sortBy, SortDirection direction) {
        String property = switch (sortBy) {
            case NAME -> NAME_PROPERTY;
            case CAPACITY_COUNT -> CAPACITY_COUNT_PROPERTY;
        };

        return Sort.by(Sort.Direction.valueOf(direction.name()), property)
                .and(Sort.by(ID_PROPERTY));
    }
}