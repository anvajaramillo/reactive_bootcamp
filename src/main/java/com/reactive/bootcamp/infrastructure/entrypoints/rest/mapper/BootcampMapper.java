package com.reactive.bootcamp.infrastructure.entrypoints.rest.mapper;

import com.reactive.bootcamp.domain.enums.BootcampSortField;
import com.reactive.bootcamp.domain.enums.SortDirection;
import com.reactive.bootcamp.domain.model.Bootcamp;
import com.reactive.bootcamp.domain.model.BootcampDetail;
import com.reactive.bootcamp.domain.model.PageModel;
import com.reactive.bootcamp.infrastructure.entrypoints.rest.dto.BootcampPageResponse;
import com.reactive.bootcamp.infrastructure.entrypoints.rest.dto.BootcampRequest;
import com.reactive.bootcamp.infrastructure.entrypoints.rest.dto.BootcampResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.ValueMapping;

@Mapper(componentModel = "spring")
public interface BootcampMapper {

    @Mapping(target = "id", ignore = true)
    Bootcamp toModel(BootcampRequest request);

    BootcampResponse toResponse(Bootcamp bootcamp);

    BootcampPageResponse toPageResponse(PageModel<BootcampDetail> page);

    @ValueMapping(source = "name", target = "NAME")
    @ValueMapping(source = "capacityCount", target = "CAPACITY_COUNT")
    @ValueMapping(source = MappingConstants.ANY_REMAINING, target = MappingConstants.THROW_EXCEPTION)
    BootcampSortField toSortField(String sortBy);

    @ValueMapping(source = "asc", target = "ASC")
    @ValueMapping(source = "desc", target = "DESC")
    @ValueMapping(source = MappingConstants.ANY_REMAINING, target = MappingConstants.THROW_EXCEPTION)
    SortDirection toSortDirection(String direction);
}