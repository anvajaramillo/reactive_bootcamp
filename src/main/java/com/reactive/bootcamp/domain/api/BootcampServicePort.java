package com.reactive.bootcamp.domain.api;

import com.reactive.bootcamp.domain.model.Bootcamp;
import reactor.core.publisher.Mono;

public interface BootcampServicePort {
    Mono<Bootcamp> registerBootcamp(Bootcamp bootcamp);
}