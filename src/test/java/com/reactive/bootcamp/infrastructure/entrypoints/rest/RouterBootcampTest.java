package com.reactive.bootcamp.infrastructure.entrypoints.rest;

import com.reactive.bootcamp.domain.api.BootcampServicePort;
import com.reactive.bootcamp.domain.enums.BootcampSortField;
import com.reactive.bootcamp.domain.enums.SortDirection;
import com.reactive.bootcamp.domain.enums.TechnicalMessage;
import com.reactive.bootcamp.domain.exceptions.BusinessException;
import com.reactive.bootcamp.domain.model.Bootcamp;
import com.reactive.bootcamp.domain.model.BootcampDetail;
import com.reactive.bootcamp.domain.model.PageModel;
import com.reactive.bootcamp.domain.model.builder.PageModelBuilder;
import com.reactive.bootcamp.infrastructure.entrypoints.rest.dto.BootcampRequest;
import com.reactive.bootcamp.infrastructure.entrypoints.rest.handler.BootcampHandler;
import com.reactive.bootcamp.infrastructure.entrypoints.rest.helper.RequestHelper;
import com.reactive.bootcamp.infrastructure.entrypoints.rest.mapper.BootcampMapper;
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
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static com.reactive.bootcamp.domain.model.builder.BootcampBuilder.aBootcamp;
import static com.reactive.bootcamp.domain.model.builder.BootcampDetailBuilder.aBootcampDetail;
import static com.reactive.bootcamp.infrastructure.entrypoints.rest.dto.builder.BootcampRequestBuilder.aBootcampRequest;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RouterBootcampTest {

    private static final String BOOTCAMPS_PATH = "/bootcamps";
    private static final String NAME_REQUIRED = "Bootcamp name is required";
    private static final String DESCRIPTION_REQUIRED = "Bootcamp description is required";
    private static final String LAUNCH_DATE_REQUIRED = "Launch date is required";
    private static final String DURATION_REQUIRED = "Duration in days is required";
    private static final String DURATION_POSITIVE = "Duration in days must be greater than 0";
    private static final String CAPACITY_IDS_REQUIRED = "Capacity ids are required";
    private static final Bootcamp REGISTERED_BOOTCAMP = aBootcamp().build();
    private static final PageModel<BootcampDetail> BOOTCAMPS_PAGE = PageModelBuilder.<BootcampDetail>aPageModel()
            .withContent(List.of(aBootcampDetail().build()))
            .build();
    private static final String INVALID_PAGE = "Page must be 0 or greater";
    private static final String SIZE_TOO_SMALL = "Size must be at least 1";
    private static final String SIZE_TOO_BIG = "Size must be at most 50";
    private static final String INVALID_SORT_BY = "Sort by must be name or capacityCount";
    private static final String INVALID_DIRECTION = "Direction must be asc or desc";
    private static final Long BOOTCAMP_ID = 1L;
    private static final BusinessException BOOTCAMP_NOT_FOUND = new BusinessException(
            TechnicalMessage.NOT_FOUND, "Bootcamp not found", "id");
    private static final Set<Long> BOOTCAMP_IDS = Set.of(BOOTCAMP_ID, 2L);
    private static final Bootcamp SAVED_BOOTCAMP = aBootcamp().withCapacityIds(null).build();

    @Mock
    private BootcampServicePort bootcampServicePort;

    @Spy
    private BootcampMapper bootcampMapper = Mappers.getMapper(BootcampMapper.class);

    @Spy
    private RequestHelper requestHelper = new RequestHelper(
            Validation.buildDefaultValidatorFactory().getValidator());

    @InjectMocks
    private BootcampHandler bootcampHandler;

    @ParameterizedTest(name = "{0}")
    @MethodSource("validRequests")
    void shouldReturnCreatedWhenRequestIsValid(String scenario, BootcampRequest request) {
        when(bootcampServicePort.registerBootcamp(any(Bootcamp.class))).thenReturn(Mono.just(REGISTERED_BOOTCAMP));

        postBootcamp(request)
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.id").isEqualTo(1)
                .jsonPath("$.name").isEqualTo("Backend Java")
                .jsonPath("$.description").isEqualTo("Reactive Java bootcamp")
                .jsonPath("$.launchDate").isEqualTo("2027-02-01")
                .jsonPath("$.durationDays").isEqualTo(60)
                .jsonPath("$.capacityIds.length()").isEqualTo(2);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidRequests")
    void shouldReturnBadRequestWhenFieldIsInvalid(String scenario, BootcampRequest request,
                                                  String param, String message) {
        postBootcamp(request)
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.errors.length()").isEqualTo(1)
                .jsonPath("$.errors[0].code").isEqualTo(400)
                .jsonPath("$.errors[0].param").isEqualTo(param)
                .jsonPath("$.errors[0].message").isEqualTo(message);

        verifyNoInteractions(bootcampServicePort);
    }

    @Test
    void shouldReturnAllErrorsWhenAllFieldsAreMissing() {
        postBootcamp(Map.of())
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.errors.length()").isEqualTo(5)
                .jsonPath("$.errors[?(@.param == 'name')].message").isEqualTo(NAME_REQUIRED)
                .jsonPath("$.errors[?(@.param == 'description')].message").isEqualTo(DESCRIPTION_REQUIRED)
                .jsonPath("$.errors[?(@.param == 'launchDate')].message").isEqualTo(LAUNCH_DATE_REQUIRED)
                .jsonPath("$.errors[?(@.param == 'durationDays')].message").isEqualTo(DURATION_REQUIRED)
                .jsonPath("$.errors[?(@.param == 'capacityIds')].message").isEqualTo(CAPACITY_IDS_REQUIRED);

        verifyNoInteractions(bootcampServicePort);
    }

    @Test
    void shouldReturnBadRequestWhenLaunchDateHasInvalidFormat() {
        postBootcamp(Map.of("launchDate", "01/02/2027"))
                .expectStatus().isBadRequest();

        verifyNoInteractions(bootcampServicePort);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("validQueries")
    void shouldReturnPageWhenQueryIsValid(String query, int page, int size,
                                          BootcampSortField sortBy, SortDirection direction) {
        when(bootcampServicePort.listBootcamps(page, size, sortBy, direction))
                .thenReturn(Mono.just(BOOTCAMPS_PAGE));

        getBootcamps(query)
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content[0].id").isEqualTo(1)
                .jsonPath("$.content[0].name").isEqualTo("Backend Java")
                .jsonPath("$.content[0].description").isEqualTo("Reactive Java bootcamp")
                .jsonPath("$.content[0].launchDate").isEqualTo("2027-02-01")
                .jsonPath("$.content[0].durationDays").isEqualTo(60)
                .jsonPath("$.content[0].capacities[0].id").isEqualTo(1)
                .jsonPath("$.content[0].capacities[0].name").isEqualTo("Backend")
                .jsonPath("$.content[0].capacities[0].technologies[0].id").isEqualTo(1)
                .jsonPath("$.content[0].capacities[0].technologies[0].name").isEqualTo("Java")
                .jsonPath("$.totalElements").isEqualTo(2)
                .jsonPath("$.errors").doesNotExist();
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("invalidQueries")
    void shouldReturnBadRequestWhenQueryIsInvalid(String query, String param, String message) {
        getBootcamps(query)
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.errors.length()").isEqualTo(1)
                .jsonPath("$.errors[0].code").isEqualTo(400)
                .jsonPath("$.errors[0].param").isEqualTo(param)
                .jsonPath("$.errors[0].message").isEqualTo(message);

        verifyNoInteractions(bootcampServicePort);
    }

    @ParameterizedTest
    @ValueSource(strings = {"page=abc", "page=", "size=abc", "size=1.5"})
    void shouldReturnBadRequestWhenQueryIsNotANumber(String query) {
        getBootcamps(query)
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.errors.length()").isEqualTo(1)
                .jsonPath("$.errors[0].code").isEqualTo(400);

        verifyNoInteractions(bootcampServicePort);
    }

    @Test
    void shouldReturnAllErrorsWhenAllQueryParamsAreInvalid() {
        getBootcamps("page=-1&size=0&sortBy=id&direction=up")
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.errors.length()").isEqualTo(4)
                .jsonPath("$.errors[?(@.param == 'page')].message").isEqualTo(INVALID_PAGE)
                .jsonPath("$.errors[?(@.param == 'size')].message").isEqualTo(SIZE_TOO_SMALL)
                .jsonPath("$.errors[?(@.param == 'sortBy')].message").isEqualTo(INVALID_SORT_BY)
                .jsonPath("$.errors[?(@.param == 'direction')].message").isEqualTo(INVALID_DIRECTION);

        verifyNoInteractions(bootcampServicePort);
    }

    @Test
    void shouldReturnNoContentWhenIdIsValid() {
        when(bootcampServicePort.deleteBootcamp(BOOTCAMP_ID)).thenReturn(Mono.empty());

        deleteBootcamp("1")
                .expectStatus().isNoContent()
                .expectHeader().exists("x-message-id")
                .expectBody().isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {"abc", "1.5", "1,2"})
    void shouldReturnBadRequestWhenIdIsNotANumber(String id) {
        deleteBootcamp(id)
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.errors.length()").isEqualTo(1)
                .jsonPath("$.errors[0].code").isEqualTo(400)
                .jsonPath("$.errors[0].message").isEqualTo("400 BAD_REQUEST \"id must be a number\"");

        verifyNoInteractions(bootcampServicePort);
    }

    @Test
    void shouldReturnNotFoundWhenBootcampDoesNotExist() {
        when(bootcampServicePort.deleteBootcamp(BOOTCAMP_ID)).thenReturn(Mono.error(BOOTCAMP_NOT_FOUND));

        deleteBootcamp("1")
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.errors.length()").isEqualTo(1)
                .jsonPath("$.errors[0].code").isEqualTo(404)
                .jsonPath("$.errors[0].param").isEqualTo("id")
                .jsonPath("$.errors[0].message").isEqualTo("Bootcamp not found");
    }

    @Test
    void shouldReturnBootcampsWithoutCapacityIdsWhenBootcampIdsAreValid() {
        when(bootcampServicePort.findBootcampsByIds(BOOTCAMP_IDS)).thenReturn(Flux.just(SAVED_BOOTCAMP));

        getBootcamps("bootcampIds=1,2")
                .expectStatus().isOk()
                .expectHeader().exists("x-message-id")
                .expectBody()
                .jsonPath("$.length()").isEqualTo(1)
                .jsonPath("$[0].id").isEqualTo(1)
                .jsonPath("$[0].name").isEqualTo("Backend Java")
                .jsonPath("$[0].description").isEqualTo("Reactive Java bootcamp")
                .jsonPath("$[0].launchDate").isEqualTo("2027-02-01")
                .jsonPath("$[0].durationDays").isEqualTo(60)
                .jsonPath("$[0].capacityIds").doesNotExist();
    }

    @Test
    void shouldReturnEmptyListWhenBootcampsDoNotExist() {
        when(bootcampServicePort.findBootcampsByIds(BOOTCAMP_IDS)).thenReturn(Flux.empty());

        getBootcamps("bootcampIds=1,2")
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.length()").isEqualTo(0);
    }

    @ParameterizedTest
    @ValueSource(strings = {"bootcampIds", "bootcampIds=", "bootcampIds=abc", "bootcampIds=1,abc", "bootcampIds=1.5"})
    void shouldReturnBadRequestWhenBootcampIdsAreNotNumbers(String query) {
        getBootcamps(query)
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.errors.length()").isEqualTo(1)
                .jsonPath("$.errors[0].code").isEqualTo(400)
                .jsonPath("$.errors[0].message")
                .isEqualTo("400 BAD_REQUEST \"Ids must be numbers separated by commas\"");

        verifyNoInteractions(bootcampServicePort);
    }

    @Test
    void shouldReturnBadRequestWhenThereAreNoBootcampIds() {
        getBootcamps("bootcampIds=,")
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.errors.length()").isEqualTo(1)
                .jsonPath("$.errors[0].code").isEqualTo(400)
                .jsonPath("$.errors[0].param").isEqualTo("bootcampIds")
                .jsonPath("$.errors[0].message").isEqualTo("Bootcamp ids are required");

        verifyNoInteractions(bootcampServicePort);
    }

    private static Stream<Arguments> validQueries() {
        return Stream.of(
                arguments("", 0, 10, BootcampSortField.NAME, SortDirection.ASC),
                arguments("page=1&size=1", 1, 1, BootcampSortField.NAME, SortDirection.ASC),
                arguments("size=50", 0, 50, BootcampSortField.NAME, SortDirection.ASC),
                arguments("sortBy=name&direction=desc", 0, 10, BootcampSortField.NAME, SortDirection.DESC),
                arguments("sortBy=capacityCount&direction=asc",
                        0, 10, BootcampSortField.CAPACITY_COUNT, SortDirection.ASC));
    }

    private static Stream<Arguments> invalidQueries() {
        return Stream.of(
                arguments("page=-1", "page", INVALID_PAGE),
                arguments("size=0", "size", SIZE_TOO_SMALL),
                arguments("size=51", "size", SIZE_TOO_BIG),
                arguments("sortBy=id", "sortBy", INVALID_SORT_BY),
                arguments("sortBy=", "sortBy", INVALID_SORT_BY),
                arguments("direction=up", "direction", INVALID_DIRECTION),
                arguments("direction=", "direction", INVALID_DIRECTION));
    }

    private static Stream<Arguments> validRequests() {
        return Stream.of(
                arguments("all fields are present", aBootcampRequest().build()),
                arguments("minimum duration", aBootcampRequest().withDurationDays(1).build()),
                arguments("empty capacity list is validated by capacity",
                        aBootcampRequest().withCapacityIds(List.of()).build()));
    }

    private static Stream<Arguments> invalidRequests() {
        return Stream.of(
                arguments("null name", aBootcampRequest().withName(null).build(), "name", NAME_REQUIRED),
                arguments("empty name", aBootcampRequest().withName("").build(), "name", NAME_REQUIRED),
                arguments("blank name", aBootcampRequest().withName(" ").build(), "name", NAME_REQUIRED),
                arguments("null description", aBootcampRequest().withDescription(null).build(),
                        "description", DESCRIPTION_REQUIRED),
                arguments("empty description", aBootcampRequest().withDescription("").build(),
                        "description", DESCRIPTION_REQUIRED),
                arguments("blank description", aBootcampRequest().withDescription(" ").build(),
                        "description", DESCRIPTION_REQUIRED),
                arguments("null launch date", aBootcampRequest().withLaunchDate(null).build(),
                        "launchDate", LAUNCH_DATE_REQUIRED),
                arguments("null duration", aBootcampRequest().withDurationDays(null).build(),
                        "durationDays", DURATION_REQUIRED),
                arguments("zero duration", aBootcampRequest().withDurationDays(0).build(),
                        "durationDays", DURATION_POSITIVE),
                arguments("negative duration", aBootcampRequest().withDurationDays(-1).build(),
                        "durationDays", DURATION_POSITIVE),
                arguments("null capacity ids", aBootcampRequest().withCapacityIds(null).build(),
                        "capacityIds", CAPACITY_IDS_REQUIRED));
    }

    private WebTestClient.ResponseSpec postBootcamp(Object body) {
        return createClient()
                .post()
                .uri(BOOTCAMPS_PATH)
                .bodyValue(body)
                .exchange();
    }

    private WebTestClient.ResponseSpec getBootcamps(String query) {
        return createClient()
                .get()
                .uri(BOOTCAMPS_PATH + "?" + query)
                .exchange();
    }

    private WebTestClient createClient() {
        return WebTestClient.bindToRouterFunction(new RouterBootcamp().bootcampRouterFunction(bootcampHandler))
                .build();
    }

    private WebTestClient.ResponseSpec deleteBootcamp(String id) {
        return createClient()
                .delete()
                .uri(BOOTCAMPS_PATH + "/{id}", id)
                .exchange();
    }
}