package com.reactive.bootcamp.infrastructure.adapters.persistenceadapter;

import com.reactive.bootcamp.domain.enums.TechnicalMessage;
import com.reactive.bootcamp.domain.exceptions.BusinessException;
import com.reactive.bootcamp.domain.exceptions.TechnicalException;
import com.reactive.bootcamp.domain.model.Bootcamp;
import com.reactive.bootcamp.infrastructure.adapters.persistenceadapter.entity.BootcampEntity;
import com.reactive.bootcamp.infrastructure.adapters.persistenceadapter.mapper.BootcampEntityMapper;
import com.reactive.bootcamp.infrastructure.adapters.persistenceadapter.repository.BootcampRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DuplicateKeyException;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import static com.reactive.bootcamp.domain.model.builder.BootcampBuilder.aBootcamp;
import static com.reactive.bootcamp.infrastructure.adapters.persistenceadapter.entity.builder.BootcampEntityBuilder.aBootcampEntity;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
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

    @Mock
    private BootcampRepository bootcampRepository;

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

    private void mockSave(Mono<BootcampEntity> result) {
        when(bootcampRepository.save(any(BootcampEntity.class))).thenReturn(result);
    }

    private void assertTechnicalException(Throwable error) {
        TechnicalException exception = assertInstanceOf(TechnicalException.class, error);
        assertEquals(TechnicalMessage.INTERNAL_ERROR, exception.getTechnicalMessage());
        assertSame(DATABASE_ERROR, exception.getCause());
    }
}