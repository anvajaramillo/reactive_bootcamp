package com.reactive.bootcamp.infrastructure.entrypoints.rest;

import com.reactive.bootcamp.domain.api.BootcampServicePort;
import com.reactive.bootcamp.domain.model.Bootcamp;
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
import org.mapstruct.factory.Mappers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static com.reactive.bootcamp.domain.model.builder.BootcampBuilder.aBootcamp;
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
        return WebTestClient.bindToRouterFunction(new RouterBootcamp().bootcampRouterFunction(bootcampHandler))
                .build()
                .post()
                .uri(BOOTCAMPS_PATH)
                .bodyValue(body)
                .exchange();
    }
}