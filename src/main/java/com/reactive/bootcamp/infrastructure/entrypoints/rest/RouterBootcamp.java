package com.reactive.bootcamp.infrastructure.entrypoints.rest;

import com.reactive.bootcamp.infrastructure.entrypoints.rest.dto.BootcampPageResponse;
import com.reactive.bootcamp.infrastructure.entrypoints.rest.dto.BootcampRequest;
import com.reactive.bootcamp.infrastructure.entrypoints.rest.dto.BootcampResponse;
import com.reactive.bootcamp.infrastructure.entrypoints.rest.handler.BootcampHandler;
import com.reactive.bootcamp.infrastructure.entrypoints.rest.util.APIResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import org.springdoc.core.annotations.RouterOperation;
import org.springdoc.core.annotations.RouterOperations;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerResponse;

import static org.springframework.web.reactive.function.server.RequestPredicates.DELETE;
import static org.springframework.web.reactive.function.server.RequestPredicates.GET;
import static org.springframework.web.reactive.function.server.RequestPredicates.POST;
import static org.springframework.web.reactive.function.server.RequestPredicates.queryParam;
import static org.springframework.web.reactive.function.server.RouterFunctions.route;

@Configuration
public class RouterBootcamp {

    private static final String BOOTCAMPS_PATH = "/bootcamps";
    private static final String BOOTCAMP_PATH = BOOTCAMPS_PATH + "/{id}";
    private static final String BOOTCAMP_IDS_PARAM = "bootcampIds";

    @Bean
    @RouterOperations({
            @RouterOperation(path = BOOTCAMPS_PATH, method = RequestMethod.POST, operation = @Operation(
                    operationId = "registerBootcamp",
                    summary = "Register a bootcamp with its capacities",
                    tags = "Bootcamps",
                    parameters = @Parameter(
                            in = ParameterIn.HEADER,
                            name = "x-message-id",
                            description = "Request identifier. Generated when it is not sent"),
                    requestBody = @RequestBody(
                            required = true,
                            content = @Content(
                                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                                    schema = @Schema(implementation = BootcampRequest.class))),
                    responses = {
                            @ApiResponse(responseCode = "201", description = "Bootcamp created",
                                    content = @Content(
                                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                                            schema = @Schema(implementation = BootcampResponse.class))),
                            @ApiResponse(responseCode = "400", description = "Invalid request or capacities rejected",
                                    content = @Content(
                                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                                            schema = @Schema(implementation = APIResponse.class))),
                            @ApiResponse(responseCode = "409", description = "Bootcamp name already exists",
                                    content = @Content(
                                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                                            schema = @Schema(implementation = APIResponse.class))),
                            @ApiResponse(responseCode = "500", description = "Unexpected error",
                                    content = @Content(
                                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                                            schema = @Schema(implementation = APIResponse.class)))
                    })),
            @RouterOperation(path = BOOTCAMPS_PATH, method = RequestMethod.GET, operation = @Operation(
                    operationId = "listBootcamps",
                    summary = "List bootcamps with their capacities and technologies, or find bootcamps by ids",
                    description = "Without bootcampIds it returns a page of bootcamps. "
                            + "With bootcampIds it returns the list of existing bootcamps, without capacities, "
                            + "and ignores the other parameters",
                    tags = "Bootcamps",
                    parameters = {
                            @Parameter(
                                    in = ParameterIn.HEADER,
                                    name = "x-message-id",
                                    description = "Request identifier. Generated when it is not sent"),
                            @Parameter(
                                    in = ParameterIn.QUERY,
                                    name = BOOTCAMP_IDS_PARAM,
                                    description = "Bootcamp ids separated by commas",
                                    example = "1,2",
                                    schema = @Schema(type = "string")),
                            @Parameter(
                                    in = ParameterIn.QUERY,
                                    name = "page",
                                    description = "Page number, starting at 0",
                                    schema = @Schema(type = "integer", defaultValue = "0", minimum = "0")),
                            @Parameter(
                                    in = ParameterIn.QUERY,
                                    name = "size",
                                    description = "Bootcamps per page",
                                    schema = @Schema(type = "integer", defaultValue = "10",
                                            minimum = "1", maximum = "50")),
                            @Parameter(
                                    in = ParameterIn.QUERY,
                                    name = "sortBy",
                                    description = "Field used to sort",
                                    schema = @Schema(type = "string", defaultValue = "name",
                                            allowableValues = {"name", "capacityCount"})),
                            @Parameter(
                                    in = ParameterIn.QUERY,
                                    name = "direction",
                                    description = "Sort direction",
                                    schema = @Schema(type = "string", defaultValue = "asc",
                                            allowableValues = {"asc", "desc"}))
                    },
                    responses = {
                            @ApiResponse(responseCode = "200", description = "Page of bootcamps or list of bootcamps",
                                    content = @Content(
                                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                                            schema = @Schema(oneOf = {
                                                    BootcampPageResponse.class, BootcampResponse[].class}))),
                            @ApiResponse(responseCode = "400", description = "Invalid request",
                                    content = @Content(
                                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                                            schema = @Schema(implementation = APIResponse.class))),
                            @ApiResponse(responseCode = "500", description = "Unexpected error",
                                    content = @Content(
                                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                                            schema = @Schema(implementation = APIResponse.class)))
                    })),
            @RouterOperation(path = BOOTCAMP_PATH, method = RequestMethod.DELETE, operation = @Operation(
                    operationId = "deleteBootcamp",
                    summary = "Delete a bootcamp with the capacities and technologies used only by it",
                    tags = "Bootcamps",
                    parameters = {
                            @Parameter(
                                    in = ParameterIn.HEADER,
                                    name = "x-message-id",
                                    description = "Request identifier. Generated when it is not sent"),
                            @Parameter(
                                    in = ParameterIn.PATH,
                                    name = "id",
                                    required = true,
                                    description = "Bootcamp id",
                                    schema = @Schema(type = "integer", format = "int64"))
                    },
                    responses = {
                            @ApiResponse(responseCode = "204", description = "Bootcamp deleted", content = @Content),
                            @ApiResponse(responseCode = "400", description = "Invalid request",
                                    content = @Content(
                                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                                            schema = @Schema(implementation = APIResponse.class))),
                            @ApiResponse(responseCode = "404", description = "Bootcamp not found",
                                    content = @Content(
                                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                                            schema = @Schema(implementation = APIResponse.class))),
                            @ApiResponse(responseCode = "500", description = "Unexpected error",
                                    content = @Content(
                                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                                            schema = @Schema(implementation = APIResponse.class)))
                    }))
    })
    public RouterFunction<ServerResponse> bootcampRouterFunction(BootcampHandler bootcampHandler) {
        return route(POST(BOOTCAMPS_PATH), bootcampHandler::registerBootcamp)
                .andRoute(GET(BOOTCAMPS_PATH).and(queryParam(BOOTCAMP_IDS_PARAM, value -> true)),
                        bootcampHandler::findBootcampsByIds)
                .andRoute(GET(BOOTCAMPS_PATH), bootcampHandler::listBootcamps)
                .andRoute(DELETE(BOOTCAMP_PATH), bootcampHandler::deleteBootcamp);
    }
}