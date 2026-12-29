package com.reactive.bootcamp.domain.usecase;

import com.reactive.bootcamp.domain.enums.TechnicalMessage;
import com.reactive.bootcamp.domain.exceptions.BusinessException;
import com.reactive.bootcamp.domain.exceptions.TechnicalException;
import com.reactive.bootcamp.domain.model.Bootcamp;
import com.reactive.bootcamp.domain.spi.BootcampPersistencePort;
import com.reactive.bootcamp.domain.spi.CapacityGateway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;

import static com.reactive.bootcamp.domain.model.builder.BootcampBuilder.aBootcamp;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BootcampUseCaseTest {

    private static final Long BOOTCAMP_ID = 1L;
    private static final List<Long> CAPACITY_IDS = List.of(1L, 2L);
    private static final Bootcamp NEW_BOOTCAMP = aBootcamp().withId(null).build();
    private static final Bootcamp SAVED_BOOTCAMP = aBootcamp().withCapacityIds(null).build();
    private static final Bootcamp REGISTERED_BOOTCAMP = aBootcamp().build();
    private static final BusinessException DUPLICATED_NAME = new BusinessException(
            TechnicalMessage.ALREADY_EXISTS, "Bootcamp name already exists", "name");
    private static final BusinessException CAPACITY_ERROR = new BusinessException(
            TechnicalMessage.INVALID_PARAMETERS, "One or more capacities do not exist", "capacityId");
    private static final TechnicalException TECHNICAL_ERROR = new TechnicalException(
            new IllegalStateException("Connection refused"), TechnicalMessage.INTERNAL_ERROR);

    @Mock
    private BootcampPersistencePort bootcampPersistencePort;

    @Mock
    private CapacityGateway capacityGateway;

    @InjectMocks
    private BootcampUseCase bootcampUseCase;

    @Test
    void shouldReturnBootcampWithCapacitiesWhenAssociationSucceeds() {
        when(bootcampPersistencePort.save(NEW_BOOTCAMP)).thenReturn(Mono.just(SAVED_BOOTCAMP));
        mockAssociation(Mono.empty());

        StepVerifier.create(bootcampUseCase.registerBootcamp(NEW_BOOTCAMP))
                .expectNext(REGISTERED_BOOTCAMP)
                .verifyComplete();

        verify(bootcampPersistencePort, never()).deleteById(anyLong());
    }

    @Test
    void shouldNotAssociateCapacitiesWhenNameAlreadyExists() {
        when(bootcampPersistencePort.save(NEW_BOOTCAMP)).thenReturn(Mono.error(DUPLICATED_NAME));

        StepVerifier.create(bootcampUseCase.registerBootcamp(NEW_BOOTCAMP))
                .expectErrorMatches(error -> error == DUPLICATED_NAME)
                .verify();

        verifyNoInteractions(capacityGateway);
    }

    @Test
    void shouldDeleteBootcampAndReturnCapacityErrorWhenCapacitiesAreRejected() {
        when(bootcampPersistencePort.save(NEW_BOOTCAMP)).thenReturn(Mono.just(SAVED_BOOTCAMP));
        mockAssociation(Mono.error(CAPACITY_ERROR));
        when(bootcampPersistencePort.deleteById(BOOTCAMP_ID)).thenReturn(Mono.empty());

        StepVerifier.create(bootcampUseCase.registerBootcamp(NEW_BOOTCAMP))
                .expectErrorMatches(error -> error == CAPACITY_ERROR)
                .verify();

        verify(bootcampPersistencePort, times(1)).deleteById(BOOTCAMP_ID);
    }

    @Test
    void shouldDeleteBootcampAndReturnTechnicalErrorWhenCapacityIsNotAvailable() {
        when(bootcampPersistencePort.save(NEW_BOOTCAMP)).thenReturn(Mono.just(SAVED_BOOTCAMP));
        mockAssociation(Mono.error(TECHNICAL_ERROR));
        when(bootcampPersistencePort.deleteById(BOOTCAMP_ID)).thenReturn(Mono.empty());

        StepVerifier.create(bootcampUseCase.registerBootcamp(NEW_BOOTCAMP))
                .expectErrorMatches(error -> error == TECHNICAL_ERROR)
                .verify();

        verify(bootcampPersistencePort, times(1)).deleteById(BOOTCAMP_ID);
    }

    @Test
    void shouldReturnCapacityErrorWhenDeleteAlsoFails() {
        when(bootcampPersistencePort.save(NEW_BOOTCAMP)).thenReturn(Mono.just(SAVED_BOOTCAMP));
        mockAssociation(Mono.error(CAPACITY_ERROR));
        when(bootcampPersistencePort.deleteById(BOOTCAMP_ID)).thenReturn(Mono.error(TECHNICAL_ERROR));

        StepVerifier.create(bootcampUseCase.registerBootcamp(NEW_BOOTCAMP))
                .expectErrorMatches(error -> error == CAPACITY_ERROR)
                .verify();
    }

    private void mockAssociation(Mono<Void> result) {
        when(capacityGateway.associateCapacities(BOOTCAMP_ID, CAPACITY_IDS)).thenReturn(result);
    }
}