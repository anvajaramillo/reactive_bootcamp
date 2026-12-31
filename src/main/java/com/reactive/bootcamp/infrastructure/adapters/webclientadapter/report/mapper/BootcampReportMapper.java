package com.reactive.bootcamp.infrastructure.adapters.webclientadapter.report.mapper;

import com.reactive.bootcamp.domain.model.BootcampDetail;
import com.reactive.bootcamp.infrastructure.adapters.webclientadapter.report.dto.BootcampReportRequest;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface BootcampReportMapper {

    @Mapping(target = "bootcampId", source = "id")
    BootcampReportRequest toRequest(BootcampDetail bootcampDetail);
}