package com.reactive.bootcamp.infrastructure.entrypoints.rest.dto.builder;

import com.reactive.bootcamp.infrastructure.entrypoints.rest.dto.BootcampDetailResponse;
import com.reactive.bootcamp.infrastructure.entrypoints.rest.dto.BootcampPageResponse;

import java.util.List;

import static com.reactive.bootcamp.infrastructure.entrypoints.rest.dto.builder.BootcampDetailResponseBuilder.aBootcampDetailResponse;

public class BootcampPageResponseBuilder {

    private List<BootcampDetailResponse> content = List.of(aBootcampDetailResponse().build());
    private int page = 0;
    private int size = 10;
    private long totalElements = 2;

    public static BootcampPageResponseBuilder aBootcampPageResponse() {
        return new BootcampPageResponseBuilder();
    }

    public BootcampPageResponseBuilder withContent(List<BootcampDetailResponse> content) {
        this.content = content;
        return this;
    }

    public BootcampPageResponseBuilder withPage(int page) {
        this.page = page;
        return this;
    }

    public BootcampPageResponseBuilder withSize(int size) {
        this.size = size;
        return this;
    }

    public BootcampPageResponseBuilder withTotalElements(long totalElements) {
        this.totalElements = totalElements;
        return this;
    }

    public BootcampPageResponse build() {
        return new BootcampPageResponse(content, page, size, totalElements);
    }
}