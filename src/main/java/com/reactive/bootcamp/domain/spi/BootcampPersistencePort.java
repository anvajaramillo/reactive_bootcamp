package com.reactive.bootcamp.domain.spi;

import com.reactive.bootcamp.domain.enums.BootcampSortField;
import com.reactive.bootcamp.domain.enums.SortDirection;
import com.reactive.bootcamp.domain.model.Bootcamp;
import com.reactive.bootcamp.domain.model.PageModel;
import reactor.core.publisher.Mono;

public interface BootcampPersistencePort {
    Mono<Bootcamp> save(Bootcamp bootcamp);
    Mono<Bootcamp> findById(Long id);
    Mono<Void> deleteById(Long id);
    Mono<PageModel<Bootcamp>> findPage(int page, int size, BootcampSortField sortBy, SortDirection direction);
}