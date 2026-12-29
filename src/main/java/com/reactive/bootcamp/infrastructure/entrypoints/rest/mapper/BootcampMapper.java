package com.reactive.bootcamp.infrastructure.entrypoints.rest.mapper;

import com.reactive.bootcamp.domain.model.Bootcamp;
import com.reactive.bootcamp.infrastructure.entrypoints.rest.dto.BootcampRequest;
import com.reactive.bootcamp.infrastructure.entrypoints.rest.dto.BootcampResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface BootcampMapper {

    @Mapping(target = "id", ignore = true)
    Bootcamp toModel(BootcampRequest request);

    BootcampResponse toResponse(Bootcamp bootcamp);
}