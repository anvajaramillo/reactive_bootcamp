package com.reactive.bootcamp.domain.usecase;

import com.reactive.bootcamp.domain.enums.BootcampSortField;
import com.reactive.bootcamp.domain.enums.SortDirection;
import com.reactive.bootcamp.domain.enums.TechnicalMessage;
import com.reactive.bootcamp.domain.exceptions.BusinessException;
import com.reactive.bootcamp.domain.exceptions.TechnicalException;
import com.reactive.bootcamp.domain.model.Bootcamp;
import com.reactive.bootcamp.domain.model.BootcampCapacities;
import com.reactive.bootcamp.domain.model.BootcampDetail;
import com.reactive.bootcamp.domain.model.Capacity;
import com.reactive.bootcamp.domain.model.PageModel;
import com.reactive.bootcamp.domain.model.builder.PageModelBuilder;
import com.reactive.bootcamp.domain.spi.BootcampPersistencePort;
import com.reactive.bootcamp.domain.spi.CapacityGateway;
import com.reactive.bootcamp.domain.spi.ReportGateway;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.util.List;
import java.util.Set;

import static com.reactive.bootcamp.domain.model.builder.BootcampBuilder.aBootcamp;
import static com.reactive.bootcamp.domain.model.builder.BootcampCapacitiesBuilder.aBootcampCapacities;
import static com.reactive.bootcamp.domain.model.builder.BootcampDetailBuilder.aBootcampDetail;
import static com.reactive.bootcamp.domain.model.builder.CapacityBuilder.aCapacity;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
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
    private static final int PAGE = 0;
    private static final int SIZE = 10;
    private static final Long OTHER_BOOTCAMP_ID = 2L;
    private static final List<Long> PAGE_IDS = List.of(OTHER_BOOTCAMP_ID, BOOTCAMP_ID);
    private static final List<Long> REPORT_IDS = List.of(BOOTCAMP_ID);
    private static final Set<Long> BOOTCAMP_IDS = Set.of(BOOTCAMP_ID, OTHER_BOOTCAMP_ID);
    private static final Bootcamp OTHER_BOOTCAMP = aBootcamp()
            .withId(OTHER_BOOTCAMP_ID)
            .withCapacityIds(null)
            .build();
    private static final List<Capacity> OTHER_CAPACITIES = List.of(aCapacity().withId(2L).build());
    private static final BootcampCapacities BOOTCAMP_CAPACITIES = aBootcampCapacities().build();
    private static final BootcampCapacities OTHER_BOOTCAMP_CAPACITIES = aBootcampCapacities()
            .withBootcampId(OTHER_BOOTCAMP_ID)
            .withCapacities(OTHER_CAPACITIES)
            .build();
    private static final BootcampDetail BOOTCAMP_DETAIL = aBootcampDetail().build();
    private static final BootcampDetail OTHER_BOOTCAMP_DETAIL = aBootcampDetail()
            .withId(OTHER_BOOTCAMP_ID)
            .withCapacities(OTHER_CAPACITIES)
            .build();
    private static final BootcampDetail DETAIL_WITHOUT_CAPACITIES = aBootcampDetail()
            .withId(OTHER_BOOTCAMP_ID)
            .withCapacities(List.of())
            .build();
    private static final PageModel<Bootcamp> BOOTCAMPS_PAGE = PageModelBuilder.<Bootcamp>aPageModel()
            .withContent(List.of(OTHER_BOOTCAMP, SAVED_BOOTCAMP))
            .build();
    private static final PageModel<Bootcamp> EMPTY_PAGE = PageModelBuilder.<Bootcamp>aPageModel().build();

    @Mock
    private BootcampPersistencePort bootcampPersistencePort;

    @Mock
    private CapacityGateway capacityGateway;

    @Mock
    private ReportGateway reportGateway;

    @Captor
    private ArgumentCaptor<Mono<BootcampDetail>> detailCaptor;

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

    @Test
    void shouldReturnPageInRequestedOrderWithCapacities() {
        mockPage(Mono.just(BOOTCAMPS_PAGE));
        when(capacityGateway.findCapacitiesByBootcampIds(PAGE_IDS))
                .thenReturn(Flux.just(BOOTCAMP_CAPACITIES, OTHER_BOOTCAMP_CAPACITIES));

        StepVerifier.create(listBootcamps())
                .expectNext(createDetailsPage(List.of(OTHER_BOOTCAMP_DETAIL, BOOTCAMP_DETAIL)))
                .verifyComplete();

        verify(capacityGateway, times(1)).findCapacitiesByBootcampIds(PAGE_IDS);
    }

    @Test
    void shouldReturnBootcampWithoutCapacitiesWhenCapacityDoesNotReturnIt() {
        mockPage(Mono.just(BOOTCAMPS_PAGE));
        when(capacityGateway.findCapacitiesByBootcampIds(PAGE_IDS)).thenReturn(Flux.just(BOOTCAMP_CAPACITIES));

        StepVerifier.create(listBootcamps())
                .expectNext(createDetailsPage(List.of(DETAIL_WITHOUT_CAPACITIES, BOOTCAMP_DETAIL)))
                .verifyComplete();
    }

    @Test
    void shouldNotCallCapacityWhenPageIsEmpty() {
        mockPage(Mono.just(EMPTY_PAGE));

        StepVerifier.create(listBootcamps())
                .expectNext(createDetailsPage(List.of()))
                .verifyComplete();

        verifyNoInteractions(capacityGateway);
    }

    @Test
    void shouldNotCallCapacityWhenPageCannotBeRead() {
        mockPage(Mono.error(TECHNICAL_ERROR));

        StepVerifier.create(listBootcamps())
                .expectErrorMatches(error -> error == TECHNICAL_ERROR)
                .verify();

        verifyNoInteractions(capacityGateway);
    }

    @Test
    void shouldReturnErrorWhenCapacitiesCannotBeRead() {
        mockPage(Mono.just(BOOTCAMPS_PAGE));
        when(capacityGateway.findCapacitiesByBootcampIds(PAGE_IDS)).thenReturn(Flux.error(TECHNICAL_ERROR));

        StepVerifier.create(listBootcamps())
                .expectErrorMatches(error -> error == TECHNICAL_ERROR)
                .verify();
    }

    @Test
    void shouldDeleteCapacitiesBeforeBootcamp() {
        when(bootcampPersistencePort.findById(BOOTCAMP_ID)).thenReturn(Mono.just(SAVED_BOOTCAMP));
        when(capacityGateway.deleteCapacitiesByBootcampId(BOOTCAMP_ID)).thenReturn(Mono.empty());
        when(bootcampPersistencePort.deleteById(BOOTCAMP_ID)).thenReturn(Mono.empty());

        StepVerifier.create(bootcampUseCase.deleteBootcamp(BOOTCAMP_ID))
                .verifyComplete();

        InOrder inOrder = inOrder(capacityGateway, bootcampPersistencePort);
        inOrder.verify(capacityGateway).deleteCapacitiesByBootcampId(BOOTCAMP_ID);
        inOrder.verify(bootcampPersistencePort).deleteById(BOOTCAMP_ID);
    }

    @Test
    void shouldReturnNotFoundWhenBootcampDoesNotExist() {
        when(bootcampPersistencePort.findById(BOOTCAMP_ID)).thenReturn(Mono.empty());

        StepVerifier.create(bootcampUseCase.deleteBootcamp(BOOTCAMP_ID))
                .expectErrorSatisfies(error -> {
                    BusinessException exception = assertInstanceOf(BusinessException.class, error);
                    assertEquals(TechnicalMessage.NOT_FOUND, exception.getTechnicalMessage());
                    assertEquals("Bootcamp not found", exception.getMessage());
                    assertEquals("id", exception.getParam());
                })
                .verify();

        assertNothingIsDeleted();
    }

    @Test
    void shouldNotDeleteAnythingWhenBootcampCannotBeFound() {
        when(bootcampPersistencePort.findById(BOOTCAMP_ID)).thenReturn(Mono.error(TECHNICAL_ERROR));

        assertDeleteFails();

        assertNothingIsDeleted();
    }

    @Test
    void shouldKeepBootcampWhenCapacitiesCannotBeDeleted() {
        when(bootcampPersistencePort.findById(BOOTCAMP_ID)).thenReturn(Mono.just(SAVED_BOOTCAMP));
        when(capacityGateway.deleteCapacitiesByBootcampId(BOOTCAMP_ID)).thenReturn(Mono.error(TECHNICAL_ERROR));

        assertDeleteFails();

        verify(bootcampPersistencePort, never()).deleteById(anyLong());
    }

    @Test
    void shouldReturnErrorWhenBootcampCannotBeDeleted() {
        when(bootcampPersistencePort.findById(BOOTCAMP_ID)).thenReturn(Mono.just(SAVED_BOOTCAMP));
        when(capacityGateway.deleteCapacitiesByBootcampId(BOOTCAMP_ID)).thenReturn(Mono.empty());
        when(bootcampPersistencePort.deleteById(BOOTCAMP_ID)).thenReturn(Mono.error(TECHNICAL_ERROR));

        assertDeleteFails();
    }

    @Test
    void shouldReturnBootcampsByIdsWithoutCallingCapacity() {
        when(bootcampPersistencePort.findByIds(BOOTCAMP_IDS)).thenReturn(Flux.just(SAVED_BOOTCAMP, OTHER_BOOTCAMP));

        StepVerifier.create(bootcampUseCase.findBootcampsByIds(BOOTCAMP_IDS))
                .expectNext(SAVED_BOOTCAMP, OTHER_BOOTCAMP)
                .verifyComplete();

        verifyNoInteractions(capacityGateway);
    }

    @Test
    void shouldReturnErrorWhenBootcampsCannotBeFoundByIds() {
        when(bootcampPersistencePort.findByIds(BOOTCAMP_IDS)).thenReturn(Flux.error(TECHNICAL_ERROR));

        StepVerifier.create(bootcampUseCase.findBootcampsByIds(BOOTCAMP_IDS))
                .expectErrorMatches(error -> error == TECHNICAL_ERROR)
                .verify();
    }

    @Test
    void shouldSendReportWithCapacitiesWhenBootcampIsRegistered() {
        mockRegistration();
        when(capacityGateway.findCapacitiesByBootcampIds(REPORT_IDS)).thenReturn(Flux.just(BOOTCAMP_CAPACITIES));

        assertBootcampIsRegistered();

        StepVerifier.create(captureReportDetail())
                .expectNext(BOOTCAMP_DETAIL)
                .verifyComplete();
    }

    @Test
    void shouldNotWaitForReportDetailWhenBootcampIsRegistered() {
        mockRegistration();

        assertBootcampIsRegistered();

        verify(reportGateway, times(1)).sendBootcampReport(eq(BOOTCAMP_ID), any());
        verify(capacityGateway, never()).findCapacitiesByBootcampIds(any());
    }

    @Test
    void shouldReturnErrorInReportDetailWhenCapacitiesCannotBeRead() {
        mockRegistration();
        when(capacityGateway.findCapacitiesByBootcampIds(REPORT_IDS)).thenReturn(Flux.error(TECHNICAL_ERROR));

        assertBootcampIsRegistered();

        StepVerifier.create(captureReportDetail())
                .expectErrorMatches(error -> error == TECHNICAL_ERROR)
                .verify();
    }

    @Test
    void shouldReturnRegisteredBootcampWhenReportCannotBeSent() {
        mockRegistration();
        doThrow(TECHNICAL_ERROR).when(reportGateway).sendBootcampReport(eq(BOOTCAMP_ID), any());

        assertBootcampIsRegistered();

        verify(reportGateway, times(1)).sendBootcampReport(eq(BOOTCAMP_ID), any());
        verify(bootcampPersistencePort, never()).deleteById(anyLong());
    }

    @Test
    void shouldNotSendReportWhenBootcampCannotBeSaved() {
        when(bootcampPersistencePort.save(NEW_BOOTCAMP)).thenReturn(Mono.error(DUPLICATED_NAME));

        StepVerifier.create(bootcampUseCase.registerBootcamp(NEW_BOOTCAMP))
                .expectErrorMatches(error -> error == DUPLICATED_NAME)
                .verify();

        verifyNoInteractions(reportGateway);
    }

    @Test
    void shouldNotSendReportWhenCapacitiesCannotBeAssociated() {
        when(bootcampPersistencePort.save(NEW_BOOTCAMP)).thenReturn(Mono.just(SAVED_BOOTCAMP));
        mockAssociation(Mono.error(CAPACITY_ERROR));
        when(bootcampPersistencePort.deleteById(BOOTCAMP_ID)).thenReturn(Mono.empty());

        StepVerifier.create(bootcampUseCase.registerBootcamp(NEW_BOOTCAMP))
                .expectErrorMatches(error -> error == CAPACITY_ERROR)
                .verify();

        verifyNoInteractions(reportGateway);
    }

    private void mockRegistration() {
        when(bootcampPersistencePort.save(NEW_BOOTCAMP)).thenReturn(Mono.just(SAVED_BOOTCAMP));
        mockAssociation(Mono.empty());
    }

    private void assertBootcampIsRegistered() {
        StepVerifier.create(bootcampUseCase.registerBootcamp(NEW_BOOTCAMP))
                .expectNext(REGISTERED_BOOTCAMP)
                .verifyComplete();
    }

    private Mono<BootcampDetail> captureReportDetail() {
        verify(reportGateway, times(1)).sendBootcampReport(eq(BOOTCAMP_ID), detailCaptor.capture());
        return detailCaptor.getValue();
    }

    private void mockAssociation(Mono<Void> result) {
        when(capacityGateway.associateCapacities(BOOTCAMP_ID, CAPACITY_IDS)).thenReturn(result);
    }

    private void mockPage(Mono<PageModel<Bootcamp>> page) {
        when(bootcampPersistencePort.findPage(PAGE, SIZE, BootcampSortField.NAME, SortDirection.ASC))
                .thenReturn(page);
    }

    private Mono<PageModel<BootcampDetail>> listBootcamps() {
        return bootcampUseCase.listBootcamps(PAGE, SIZE, BootcampSortField.NAME, SortDirection.ASC);
    }

    private PageModel<BootcampDetail> createDetailsPage(List<BootcampDetail> details) {
        return PageModelBuilder.<BootcampDetail>aPageModel().withContent(details).build();
    }

    private void assertDeleteFails() {
        StepVerifier.create(bootcampUseCase.deleteBootcamp(BOOTCAMP_ID))
                .expectErrorMatches(error -> error == TECHNICAL_ERROR)
                .verify();
    }

    private void assertNothingIsDeleted() {
        verifyNoInteractions(capacityGateway);
        verify(bootcampPersistencePort, never()).deleteById(anyLong());
    }
}