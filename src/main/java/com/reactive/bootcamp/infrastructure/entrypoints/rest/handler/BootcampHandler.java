package com.reactive.bootcamp.infrastructure.entrypoints.rest.handler;

import com.reactive.bootcamp.domain.api.BootcampServicePort;
import com.reactive.bootcamp.domain.enums.TechnicalMessage;
import com.reactive.bootcamp.infrastructure.entrypoints.rest.dto.BootcampIdsRequest;
import com.reactive.bootcamp.infrastructure.entrypoints.rest.dto.BootcampListRequest;
import com.reactive.bootcamp.infrastructure.entrypoints.rest.dto.BootcampRequest;
import com.reactive.bootcamp.infrastructure.entrypoints.rest.factory.ResponseFactory;
import com.reactive.bootcamp.infrastructure.entrypoints.rest.helper.RequestHelper;
import com.reactive.bootcamp.infrastructure.entrypoints.rest.mapper.BootcampMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;

@Component
@RequiredArgsConstructor
public class BootcampHandler {

    private static final String ID_PARAM = "id";
    private static final String BOOTCAMP_IDS_PARAM = "bootcampIds";
    private static final String PAGE_PARAM = "page";
    private static final String SIZE_PARAM = "size";
    private static final String SORT_BY_PARAM = "sortBy";
    private static final String DIRECTION_PARAM = "direction";
    private static final int DEFAULT_PAGE = 0;
    private static final int DEFAULT_SIZE = 10;
    private static final String DEFAULT_SORT_BY = "name";
    private static final String DEFAULT_DIRECTION = "asc";

    private final BootcampServicePort bootcampServicePort;
    private final BootcampMapper bootcampMapper;
    private final RequestHelper requestHelper;

    public Mono<ServerResponse> registerBootcamp(ServerRequest request) {
        String messageId = requestHelper.getMessageId(request);
        return requestHelper.getValidBody(request, BootcampRequest.class)
                .map(bootcampMapper::toModel)
                .flatMap(bootcampServicePort::registerBootcamp)
                .map(bootcampMapper::toResponse)
                .flatMap(response -> ResponseFactory.buildSuccessResponse(
                        TechnicalMessage.CREATED, messageId, response))
                .onErrorResume(ex -> ErrorHandler.handle(ex, messageId));
    }

    public Mono<ServerResponse> listBootcamps(ServerRequest request) {
        String messageId = requestHelper.getMessageId(request);
        return Mono.fromCallable(() -> buildListRequest(request))
                .doOnNext(requestHelper::validate)
                .flatMap(listRequest -> bootcampServicePort.listBootcamps(
                        listRequest.page(),
                        listRequest.size(),
                        bootcampMapper.toSortField(listRequest.sortBy()),
                        bootcampMapper.toSortDirection(listRequest.direction())))
                .map(bootcampMapper::toPageResponse)
                .flatMap(response -> ResponseFactory.buildSuccessResponse(
                        TechnicalMessage.OK, messageId, response))
                .onErrorResume(ex -> ErrorHandler.handle(ex, messageId));
    }

    public Mono<ServerResponse> findBootcampsByIds(ServerRequest request) {
        String messageId = requestHelper.getMessageId(request);
        return Mono.fromCallable(() -> new BootcampIdsRequest(requestHelper.getQueryIds(request, BOOTCAMP_IDS_PARAM)))
                .doOnNext(requestHelper::validate)
                .flatMapMany(idsRequest -> bootcampServicePort.findBootcampsByIds(idsRequest.bootcampIds()))
                .map(bootcampMapper::toResponse)
                .collectList()
                .flatMap(response -> ResponseFactory.buildSuccessResponse(
                        TechnicalMessage.OK, messageId, response))
                .onErrorResume(ex -> ErrorHandler.handle(ex, messageId));
    }

    public Mono<ServerResponse> deleteBootcamp(ServerRequest request) {
        String messageId = requestHelper.getMessageId(request);
        return Mono.fromCallable(() -> requestHelper.getPathId(request, ID_PARAM))
                .flatMap(bootcampServicePort::deleteBootcamp)
                .then(Mono.defer(() -> ResponseFactory.buildEmptyResponse(
                        TechnicalMessage.NO_CONTENT, messageId)))
                .onErrorResume(ex -> ErrorHandler.handle(ex, messageId));
    }

    private BootcampListRequest buildListRequest(ServerRequest request) {
        return new BootcampListRequest(
                requestHelper.getQueryInt(request, PAGE_PARAM, DEFAULT_PAGE),
                requestHelper.getQueryInt(request, SIZE_PARAM, DEFAULT_SIZE),
                request.queryParam(SORT_BY_PARAM).orElse(DEFAULT_SORT_BY),
                request.queryParam(DIRECTION_PARAM).orElse(DEFAULT_DIRECTION));
    }
}