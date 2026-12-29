package com.reactive.bootcamp.infrastructure.adapters.persistenceadapter.repository;

import com.reactive.bootcamp.infrastructure.adapters.persistenceadapter.entity.BootcampEntity;
import org.springframework.data.r2dbc.repository.R2dbcRepository;

public interface BootcampRepository extends R2dbcRepository<BootcampEntity, Long> {
}