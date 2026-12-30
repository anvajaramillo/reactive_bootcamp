package com.reactive.bootcamp.infrastructure.adapters.persistenceadapter;

import com.reactive.bootcamp.domain.enums.BootcampSortField;
import com.reactive.bootcamp.domain.enums.SortDirection;
import com.reactive.bootcamp.domain.enums.TechnicalMessage;
import com.reactive.bootcamp.domain.exceptions.BusinessException;
import com.reactive.bootcamp.domain.exceptions.TechnicalException;
import com.reactive.bootcamp.domain.model.Bootcamp;
import com.reactive.bootcamp.domain.model.PageModel;
import com.reactive.bootcamp.domain.model.builder.PageModelBuilder;
import com.reactive.bootcamp.infrastructure.adapters.persistenceadapter.entity.BootcampEntity;
import com.reactive.bootcamp.infrastructure.adapters.persistenceadapter.mapper.BootcampEntityMapper;
import com.reactive.bootcamp.infrastructure.adapters.persistenceadapter.repository.BootcampRepository;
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
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.repository.query.FluentQuery;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Stream;

import static com.reactive.bootcamp.domain.model.builder.BootcampBuilder.aBootcamp;
import static com.reactive.bootcamp.infrastructure.adapters.persistenceadapter.entity.builder.BootcampEntityBuilder.aBootcampEntity;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.assertArg;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BootcampPersistenceAdapterTest {

    private static final Long BOOTCAMP_ID = 1L;
    private static final Bootcamp NEW_BOOTCAMP = aBootcamp().withId(null).build();
    private static final Bootcamp SAVED_BOOTCAMP = aBootcamp().withCapacityIds(null).build();
    private static final BootcampEntity NEW_BOOTCAMP_ENTITY = aBootcampEntity().withId(null).build();
    private static final BootcampEntity BOOTCAMP_ENTITY = aBootcampEntity().build();
    private static final DataAccessResourceFailureException DATABASE_ERROR =
            new DataAccessResourceFailureException("Connection refused");
    private static final DuplicateKeyException DUPLICATED_NAME = new DuplicateKeyException("bootcamp_unique");
    private static final int PAGE = 1;
    private static final int SIZE = 10;
    private static final long TOTAL_ELEMENTS = 11;
    private static final PageModel<Bootcamp> BOOTCAMPS_PAGE = PageModelBuilder.<Bootcamp>aPageModel()
            .withContent(List.of(SAVED_BOOTCAMP))
            .withPage(PAGE)
            .withSize(SIZE)
            .withTotalElements(TOTAL_ELEMENTS)
            .build();
    private static final Set<Long> BOOTCAMP_IDS = Set.of(BOOTCAMP_ID, 2L);

    @Mock
    private BootcampRepository bootcampRepository;

    @Mock
    private FluentQuery.ReactiveFluentQuery<BootcampEntity> fluentQuery;

    @Spy
    private BootcampEntityMapper bootcampEntityMapper = Mappers.getMapper(BootcampEntityMapper.class);

    @InjectMocks
    private BootcampPersistenceAdapter bootcampPersistenceAdapter;

    @Test
    void shouldReturnBootcampWithGeneratedId() {
        mockSave(Mono.just(BOOTCAMP_ENTITY));

        StepVerifier.create(bootcampPersistenceAdapter.save(NEW_BOOTCAMP))
                .expectNext(SAVED_BOOTCAMP)
                .verifyComplete();
    }

    @Test
    void shouldSaveBootcampDataWithCapacityCount() {
        mockSave(Mono.just(BOOTCAMP_ENTITY));

        StepVerifier.create(bootcampPersistenceAdapter.save(NEW_BOOTCAMP))
                .expectNextCount(1)
                .verifyComplete();

        verify(bootcampRepository).save(assertArg(entity -> assertThat(entity)
                .usingRecursiveComparison()
                .isEqualTo(NEW_BOOTCAMP_ENTITY)));
    }

    @Test
    void shouldReturnBusinessExceptionWhenNameIsDuplicated() {
        mockSave(Mono.error(DUPLICATED_NAME));

        StepVerifier.create(bootcampPersistenceAdapter.save(NEW_BOOTCAMP))
                .expectErrorSatisfies(error -> {
                    BusinessException exception = assertInstanceOf(BusinessException.class, error);
                    assertEquals(TechnicalMessage.ALREADY_EXISTS, exception.getTechnicalMessage());
                    assertEquals("Bootcamp name already exists", exception.getMessage());
                    assertEquals("name", exception.getParam());
                })
                .verify();
    }

    @Test
    void shouldReturnTechnicalExceptionWhenSaveFails() {
        mockSave(Mono.error(DATABASE_ERROR));

        StepVerifier.create(bootcampPersistenceAdapter.save(NEW_BOOTCAMP))
                .expectErrorSatisfies(this::assertTechnicalException)
                .verify();
    }

    @Test
    void shouldCompleteWhenBootcampIsDeleted() {
        when(bootcampRepository.deleteById(BOOTCAMP_ID)).thenReturn(Mono.empty());

        StepVerifier.create(bootcampPersistenceAdapter.deleteById(BOOTCAMP_ID))
                .verifyComplete();
    }

    @Test
    void shouldReturnTechnicalExceptionWhenDeleteFails() {
        when(bootcampRepository.deleteById(BOOTCAMP_ID)).thenReturn(Mono.error(DATABASE_ERROR));

        StepVerifier.create(bootcampPersistenceAdapter.deleteById(BOOTCAMP_ID))
                .expectErrorSatisfies(this::assertTechnicalException)
                .verify();
    }

    @ParameterizedTest
    @MethodSource("sortOptions")
    void shouldReturnRequestedPageSorted(BootcampSortField sortBy, SortDirection direction, Sort expectedSort) {
        PageRequest pageRequest = PageRequest.of(PAGE, SIZE, expectedSort);
        mockFindBy();
        when(fluentQuery.page(pageRequest)).thenReturn(Mono.just(
                new PageImpl<>(List.of(BOOTCAMP_ENTITY), pageRequest, TOTAL_ELEMENTS)));

        StepVerifier.create(bootcampPersistenceAdapter.findPage(PAGE, SIZE, sortBy, direction))
                .expectNext(BOOTCAMPS_PAGE)
                .verifyComplete();
    }

    @Test
    void shouldReturnTechnicalExceptionWhenFindPageFails() {
        mockFindBy();
        when(fluentQuery.page(any())).thenReturn(Mono.error(DATABASE_ERROR));

        StepVerifier.create(bootcampPersistenceAdapter.findPage(
                        PAGE, SIZE, BootcampSortField.NAME, SortDirection.ASC))
                .expectErrorSatisfies(this::assertTechnicalException)
                .verify();
    }

    @Test
    void shouldReturnBootcampWhenIdExists() {
        when(bootcampRepository.findById(BOOTCAMP_ID)).thenReturn(Mono.just(BOOTCAMP_ENTITY));

        StepVerifier.create(bootcampPersistenceAdapter.findById(BOOTCAMP_ID))
                .expectNext(SAVED_BOOTCAMP)
                .verifyComplete();
    }

    @Test
    void shouldReturnEmptyWhenIdDoesNotExist() {
        when(bootcampRepository.findById(BOOTCAMP_ID)).thenReturn(Mono.empty());

        StepVerifier.create(bootcampPersistenceAdapter.findById(BOOTCAMP_ID))
                .verifyComplete();
    }

    @Test
    void shouldReturnTechnicalExceptionWhenFindByIdFails() {
        when(bootcampRepository.findById(BOOTCAMP_ID)).thenReturn(Mono.error(DATABASE_ERROR));

        StepVerifier.create(bootcampPersistenceAdapter.findById(BOOTCAMP_ID))
                .expectErrorSatisfies(this::assertTechnicalException)
                .verify();
    }

    @Test
    void shouldReturnOnlyExistingBootcampsByIds() {
        when(bootcampRepository.findAllById(BOOTCAMP_IDS)).thenReturn(Flux.just(BOOTCAMP_ENTITY));

        StepVerifier.create(bootcampPersistenceAdapter.findByIds(BOOTCAMP_IDS))
                .expectNext(SAVED_BOOTCAMP)
                .verifyComplete();
    }

    @Test
    void shouldReturnTechnicalExceptionWhenFindByIdsFails() {
        when(bootcampRepository.findAllById(BOOTCAMP_IDS)).thenReturn(Flux.error(DATABASE_ERROR));

        StepVerifier.create(bootcampPersistenceAdapter.findByIds(BOOTCAMP_IDS))
                .expectErrorSatisfies(this::assertTechnicalException)
                .verify();
    }

    private void mockSave(Mono<BootcampEntity> result) {
        when(bootcampRepository.save(any(BootcampEntity.class))).thenReturn(result);
    }

    private void assertTechnicalException(Throwable error) {
        TechnicalException exception = assertInstanceOf(TechnicalException.class, error);
        assertEquals(TechnicalMessage.INTERNAL_ERROR, exception.getTechnicalMessage());
        assertSame(DATABASE_ERROR, exception.getCause());
    }

    private static Stream<Arguments> sortOptions() {
        return Stream.of(
                arguments(BootcampSortField.NAME, SortDirection.ASC,
                        Sort.by(Sort.Order.asc("name"), Sort.Order.asc("id"))),
                arguments(BootcampSortField.NAME, SortDirection.DESC,
                        Sort.by(Sort.Order.desc("name"), Sort.Order.asc("id"))),
                arguments(BootcampSortField.CAPACITY_COUNT, SortDirection.ASC,
                        Sort.by(Sort.Order.asc("capacityCount"), Sort.Order.asc("id"))),
                arguments(BootcampSortField.CAPACITY_COUNT, SortDirection.DESC,
                        Sort.by(Sort.Order.desc("capacityCount"), Sort.Order.asc("id"))));
    }

    private void mockFindBy() {
        when(bootcampRepository.findBy(any(), any())).thenAnswer(invocation -> {
            Function<FluentQuery.ReactiveFluentQuery<BootcampEntity>, Object> query = invocation.getArgument(1);
            return query.apply(fluentQuery);
        });
    }
}