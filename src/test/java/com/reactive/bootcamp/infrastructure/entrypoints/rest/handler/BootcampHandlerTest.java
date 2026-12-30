package com.reactive.bootcamp.infrastructure.entrypoints.rest.handler;

import com.reactive.bootcamp.domain.api.BootcampServicePort;
import com.reactive.bootcamp.domain.enums.BootcampSortField;
import com.reactive.bootcamp.domain.enums.SortDirection;
import com.reactive.bootcamp.domain.enums.TechnicalMessage;
import com.reactive.bootcamp.domain.exceptions.BusinessException;
import com.reactive.bootcamp.domain.exceptions.TechnicalException;
import com.reactive.bootcamp.domain.model.Bootcamp;
import com.reactive.bootcamp.domain.model.BootcampDetail;
import com.reactive.bootcamp.domain.model.PageModel;
import com.reactive.bootcamp.domain.model.builder.PageModelBuilder;
import com.reactive.bootcamp.infrastructure.entrypoints.rest.dto.BootcampPageResponse;
import com.reactive.bootcamp.infrastructure.entrypoints.rest.dto.BootcampRequest;
import com.reactive.bootcamp.infrastructure.entrypoints.rest.dto.BootcampResponse;
import com.reactive.bootcamp.infrastructure.entrypoints.rest.helper.RequestHelper;
import com.reactive.bootcamp.infrastructure.entrypoints.rest.mapper.BootcampMapper;
import com.reactive.bootcamp.infrastructure.entrypoints.rest.util.APIResponse;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mapstruct.factory.Mappers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.reactive.function.server.MockServerRequest;
import org.springframework.web.reactive.function.server.EntityResponse;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static com.reactive.bootcamp.domain.model.builder.BootcampBuilder.aBootcamp;
import static com.reactive.bootcamp.domain.model.builder.BootcampDetailBuilder.aBootcampDetail;
import static com.reactive.bootcamp.infrastructure.entrypoints.rest.dto.builder.BootcampPageResponseBuilder.aBootcampPageResponse;
import static com.reactive.bootcamp.infrastructure.entrypoints.rest.dto.builder.BootcampRequestBuilder.aBootcampRequest;
import static com.reactive.bootcamp.infrastructure.entrypoints.rest.dto.builder.BootcampResponseBuilder.aBootcampResponse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BootcampHandlerTest {

    private static final BootcampRequest VALID_REQUEST = aBootcampRequest().build();
    private static final BootcampRequest INVALID_REQUEST = aBootcampRequest().withName("").build();
    private static final Bootcamp NEW_BOOTCAMP = aBootcamp().withId(null).build();
    private static final Bootcamp REGISTERED_BOOTCAMP = aBootcamp().build();
    private static final BootcampResponse BOOTCAMP_RESPONSE = aBootcampResponse().build();
    private static final TechnicalException TECHNICAL_ERROR = new TechnicalException(
            new IllegalStateException("Connection refused"), TechnicalMessage.INTERNAL_ERROR);
    private static final PageModel<BootcampDetail> BOOTCAMPS_PAGE = PageModelBuilder.<BootcampDetail>aPageModel()
            .withContent(List.of(aBootcampDetail().build()))
            .build();
    private static final BootcampPageResponse PAGE_RESPONSE = aBootcampPageResponse().build();
    private static final MockServerRequest DEFAULT_LIST_REQUEST = MockServerRequest.builder().build();
    private static final Long BOOTCAMP_ID = 1L;
    private static final BusinessException BOOTCAMP_NOT_FOUND = new BusinessException(
            TechnicalMessage.NOT_FOUND, "Bootcamp not found", "id");
    private static final Set<Long> BOOTCAMP_IDS = Set.of(BOOTCAMP_ID, 2L);
    private static final Bootcamp SAVED_BOOTCAMP = aBootcamp().withCapacityIds(null).build();
    private static final List<BootcampResponse> BOOTCAMPS_RESPONSE = List.of(
            aBootcampResponse().withCapacityIds(null).build());

    @Mock
    private BootcampServicePort bootcampServicePort;

    @Spy
    private BootcampMapper bootcampMapper = Mappers.getMapper(BootcampMapper.class);

    @Spy
    private RequestHelper requestHelper = new RequestHelper(
            Validation.buildDefaultValidatorFactory().getValidator());

    @InjectMocks
    private BootcampHandler bootcampHandler;

    @Test
    void shouldReturnCreatedWithBootcampInBody() {
        when(bootcampServicePort.registerBootcamp(NEW_BOOTCAMP)).thenReturn(Mono.just(REGISTERED_BOOTCAMP));

        StepVerifier.create(bootcampHandler.registerBootcamp(createRequest(Mono.just(VALID_REQUEST))))
                .assertNext(response -> {
                    EntityResponse<?> entityResponse = assertInstanceOf(EntityResponse.class, response);
                    assertEquals(HttpStatus.CREATED, response.statusCode());
                    assertEquals(BOOTCAMP_RESPONSE, entityResponse.entity());
                })
                .verifyComplete();
    }

    @ParameterizedTest(name = "{0}: {3}")
    @MethodSource("businessErrors")
    void shouldReturnBusinessErrorInBody(HttpStatus status, TechnicalMessage technicalMessage,
                                         String param, String message) {
        when(bootcampServicePort.registerBootcamp(NEW_BOOTCAMP))
                .thenReturn(Mono.error(new BusinessException(technicalMessage, message, param)));

        StepVerifier.create(bootcampHandler.registerBootcamp(createRequest(Mono.just(VALID_REQUEST))))
                .assertNext(response -> {
                    EntityResponse<?> entityResponse = assertInstanceOf(EntityResponse.class, response);
                    APIResponse body = assertInstanceOf(APIResponse.class, entityResponse.entity());
                    assertEquals(status, response.statusCode());
                    assertEquals(param, body.errors().getFirst().param());
                    assertEquals(message, body.errors().getFirst().message());
                })
                .verifyComplete();
    }

    @Test
    void shouldReturnBadRequestWhenFieldsAreInvalid() {
        assertStatus(Mono.just(INVALID_REQUEST), HttpStatus.BAD_REQUEST);

        verifyNoInteractions(bootcampServicePort);
    }

    @Test
    void shouldReturnBadRequestWhenBodyIsMissing() {
        assertStatus(Mono.empty(), HttpStatus.BAD_REQUEST);

        verifyNoInteractions(bootcampServicePort);
    }

    @Test
    void shouldReturnInternalErrorWhenServiceFails() {
        when(bootcampServicePort.registerBootcamp(NEW_BOOTCAMP)).thenReturn(Mono.error(TECHNICAL_ERROR));

        assertStatus(Mono.just(VALID_REQUEST), HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @Test
    void shouldReturnOkWithPageInBody() {
        when(bootcampServicePort.listBootcamps(0, 10, BootcampSortField.NAME, SortDirection.ASC))
                .thenReturn(Mono.just(BOOTCAMPS_PAGE));

        StepVerifier.create(bootcampHandler.listBootcamps(DEFAULT_LIST_REQUEST))
                .assertNext(response -> {
                    EntityResponse<?> entityResponse = assertInstanceOf(EntityResponse.class, response);
                    assertEquals(HttpStatus.OK, response.statusCode());
                    assertEquals(PAGE_RESPONSE, entityResponse.entity());
                })
                .verifyComplete();
    }

    @Test
    void shouldSendQueryParamsToService() {
        when(bootcampServicePort.listBootcamps(2, 5, BootcampSortField.CAPACITY_COUNT, SortDirection.DESC))
                .thenReturn(Mono.just(BOOTCAMPS_PAGE));
        MockServerRequest request = MockServerRequest.builder()
                .queryParam("page", "2")
                .queryParam("size", "5")
                .queryParam("sortBy", "capacityCount")
                .queryParam("direction", "desc")
                .build();

        assertListStatus(request, HttpStatus.OK);
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "abc"})
    void shouldReturnBadRequestWhenQueryParamsAreInvalid(String size) {
        assertListStatus(MockServerRequest.builder().queryParam("size", size).build(), HttpStatus.BAD_REQUEST);

        verifyNoInteractions(bootcampServicePort);
    }

    @Test
    void shouldReturnInternalErrorWhenListFails() {
        when(bootcampServicePort.listBootcamps(0, 10, BootcampSortField.NAME, SortDirection.ASC))
                .thenReturn(Mono.error(TECHNICAL_ERROR));

        assertListStatus(DEFAULT_LIST_REQUEST, HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @Test
    void shouldReturnNoContentWithoutBodyWhenBootcampIsDeleted() {
        when(bootcampServicePort.deleteBootcamp(BOOTCAMP_ID)).thenReturn(Mono.empty());

        StepVerifier.create(deleteBootcamp("1"))
                .assertNext(response -> {
                    assertEquals(HttpStatus.NO_CONTENT, response.statusCode());
                    assertFalse(response instanceof EntityResponse);
                })
                .verifyComplete();

        verify(bootcampServicePort, times(1)).deleteBootcamp(BOOTCAMP_ID);
    }

    @Test
    void shouldReturnBadRequestWhenIdIsNotANumber() {
        assertDeleteStatus("abc", HttpStatus.BAD_REQUEST);

        verifyNoInteractions(bootcampServicePort);
    }

    @Test
    void shouldReturnNotFoundWhenBootcampDoesNotExist() {
        when(bootcampServicePort.deleteBootcamp(BOOTCAMP_ID)).thenReturn(Mono.error(BOOTCAMP_NOT_FOUND));

        assertDeleteStatus("1", HttpStatus.NOT_FOUND);
    }

    @Test
    void shouldReturnInternalErrorWhenDeleteFails() {
        when(bootcampServicePort.deleteBootcamp(BOOTCAMP_ID)).thenReturn(Mono.error(TECHNICAL_ERROR));

        assertDeleteStatus("1", HttpStatus.INTERNAL_SERVER_ERROR);
    }

    @Test
    void shouldReturnOkWithBootcampsInBody() {
        when(bootcampServicePort.findBootcampsByIds(BOOTCAMP_IDS)).thenReturn(Flux.just(SAVED_BOOTCAMP));

        StepVerifier.create(findBootcamps("1,2"))
                .assertNext(response -> {
                    EntityResponse<?> entityResponse = assertInstanceOf(EntityResponse.class, response);
                    assertEquals(HttpStatus.OK, response.statusCode());
                    assertEquals(BOOTCAMPS_RESPONSE, entityResponse.entity());
                })
                .verifyComplete();
    }

    @Test
    void shouldSendRepeatedIdsOnlyOnce() {
        when(bootcampServicePort.findBootcampsByIds(BOOTCAMP_IDS)).thenReturn(Flux.just(SAVED_BOOTCAMP));

        assertFindStatus("1,2,1", HttpStatus.OK);

        verify(bootcampServicePort, times(1)).findBootcampsByIds(BOOTCAMP_IDS);
    }

    @ParameterizedTest
    @ValueSource(strings = {"1,abc", ","})
    void shouldReturnBadRequestWhenBootcampIdsAreInvalid(String bootcampIds) {
        assertFindStatus(bootcampIds, HttpStatus.BAD_REQUEST);

        verifyNoInteractions(bootcampServicePort);
    }

    @Test
    void shouldReturnInternalErrorWhenBootcampsCannotBeFound() {
        when(bootcampServicePort.findBootcampsByIds(BOOTCAMP_IDS)).thenReturn(Flux.error(TECHNICAL_ERROR));

        assertFindStatus("1,2", HttpStatus.INTERNAL_SERVER_ERROR);
    }

    private static Stream<Arguments> businessErrors() {
        return Stream.of(
                arguments(HttpStatus.CONFLICT, TechnicalMessage.ALREADY_EXISTS,
                        "name", "Bootcamp name already exists"),
                arguments(HttpStatus.BAD_REQUEST, TechnicalMessage.INVALID_PARAMETERS,
                        "capacityId", "One or more capacities do not exist"));
    }

    private void assertStatus(Mono<BootcampRequest> body, HttpStatus expectedStatus) {
        StepVerifier.create(bootcampHandler.registerBootcamp(createRequest(body)))
                .expectNextMatches(response -> response.statusCode().equals(expectedStatus))
                .verifyComplete();
    }

    private void assertListStatus(MockServerRequest request, HttpStatus expectedStatus) {
        StepVerifier.create(bootcampHandler.listBootcamps(request))
                .expectNextMatches(response -> response.statusCode().equals(expectedStatus))
                .verifyComplete();
    }

    private MockServerRequest createRequest(Mono<BootcampRequest> body) {
        return MockServerRequest.builder().body(body);
    }

    private void assertDeleteStatus(String id, HttpStatus expectedStatus) {
        StepVerifier.create(deleteBootcamp(id))
                .expectNextMatches(response -> response.statusCode().equals(expectedStatus))
                .verifyComplete();
    }

    private Mono<ServerResponse> deleteBootcamp(String id) {
        return bootcampHandler.deleteBootcamp(MockServerRequest.builder().pathVariable("id", id).build());
    }

    private void assertFindStatus(String bootcampIds, HttpStatus expectedStatus) {
        StepVerifier.create(findBootcamps(bootcampIds))
                .expectNextMatches(response -> response.statusCode().equals(expectedStatus))
                .verifyComplete();
    }

    private Mono<ServerResponse> findBootcamps(String bootcampIds) {
        return bootcampHandler.findBootcampsByIds(
                MockServerRequest.builder().queryParam("bootcampIds", bootcampIds).build());
    }
}