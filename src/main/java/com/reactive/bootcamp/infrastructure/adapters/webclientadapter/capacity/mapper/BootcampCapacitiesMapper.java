package com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.mapper;

import com.reactive.bootcamp.domain.model.BootcampCapacities;
import com.reactive.bootcamp.infrastructure.adapters.webclientadapter.capacity.dto.BootcampCapacitiesResponse;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface BootcampCapacitiesMapper {

    BootcampCapacities toModel(BootcampCapacitiesResponse response);
}