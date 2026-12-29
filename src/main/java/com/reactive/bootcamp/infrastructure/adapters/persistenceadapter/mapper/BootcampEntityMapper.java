package com.reactive.bootcamp.infrastructure.adapters.persistenceadapter.mapper;

import com.reactive.bootcamp.domain.model.Bootcamp;
import com.reactive.bootcamp.infrastructure.adapters.persistenceadapter.entity.BootcampEntity;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface BootcampEntityMapper {

    @Mapping(target = "capacityIds", ignore = true)
    Bootcamp toModel(BootcampEntity entity);

    @Mapping(target = "capacityCount", expression = "java(bootcamp.capacityIds().size())")
    BootcampEntity toEntity(Bootcamp bootcamp);
}