package com.reactive.bootcamp.infrastructure.entrypoints.rest.handler;

import com.reactive.bootcamp.domain.api.BootcampServicePort;
import com.reactive.bootcamp.domain.enums.TechnicalMessage;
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
}