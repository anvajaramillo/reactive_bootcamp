package com.reactive.bootcamp.domain.model;

import java.util.List;

public record PageModel<T>(List<T> content, int page, int size, long totalElements) {

    public static <T> PageModel<T> aPageModel(PageModel<?> pageModel, List<T> content) {
        return new PageModel<>(content, pageModel.page(), pageModel.size(), pageModel.totalElements());
    }
}