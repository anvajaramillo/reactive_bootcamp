package com.reactive.bootcamp.domain.api;

import com.reactive.bootcamp.domain.enums.BootcampSortField;
import com.reactive.bootcamp.domain.enums.SortDirection;
import com.reactive.bootcamp.domain.model.Bootcamp;
import com.reactive.bootcamp.domain.model.BootcampDetail;
import com.reactive.bootcamp.domain.model.PageModel;
import reactor.core.publisher.Mono;

public interface BootcampServicePort {
    Mono<Bootcamp> registerBootcamp(Bootcamp bootcamp);
    Mono<PageModel<BootcampDetail>> listBootcamps(int page, int size, BootcampSortField sortBy,
                                                  SortDirection direction);
    Mono<Void> deleteBootcamp(Long bootcampId);
}