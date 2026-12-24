package uk.gov.hmcts.opal.filehandler.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.azure.storage.blob.BlobClient;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobServiceClient;
import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.test.util.ReflectionTestUtils;
import uk.gov.hmcts.opal.filehandler.entity.InterfaceFileEntity;
import uk.gov.hmcts.opal.filehandler.entity.VpfpoRegistrationEntity;
import uk.gov.hmcts.opal.filehandler.entity.VpfpoRegistrationStatus;
import uk.gov.hmcts.opal.filehandler.repository.VpfpoRegistrationsRepository;

@ExtendWith(MockitoExtension.class)
class VpfpoAcknowledgementsServiceTest {

    @Mock
    private VpfpoRegistrationsRepository repository;

    @Mock
    private PlatformTransactionManager transactionManager;

    @Mock
    private BlobServiceClient blobServiceClient;

    @Mock
    private BlobContainerClient blobContainerClient;

    @Mock
    private BlobClient blobClient;

    @Mock
    private VpfpoAcknowledgementXmlService xmlService;

    private VpfpoAcknowledgementsService service;

    private final Logger logger = (Logger) LoggerFactory.getLogger(VpfpoAcknowledgementsService.class);
    private final ListAppender<ILoggingEvent> logAppender = new ListAppender<>();

    @BeforeEach
    void setUp() {
        logAppender.start();
        logger.addAppender(logAppender);

        service = new VpfpoAcknowledgementsService(
            blobServiceClient,
            repository,
            new TransactionTemplate(transactionManager),
            xmlService);

        ReflectionTestUtils.setField(service, "containerName", "vpfpo-acknowledgements");
    }

    @AfterEach
    void tearDown() {
        logger.detachAppender(logAppender);
        logAppender.stop();
    }

    @Test
    void generateAcknowledgements_updatesRegistrationsAfterGeneration() {
        VpfpoRegistrationEntity registration = registration();
        registration.setRetryCount(6);

        when(repository.findAllByAcknowledgedFalse()).thenReturn(List.of(registration));
        when(transactionManager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        when(blobServiceClient.getBlobContainerClient(anyString())).thenReturn(blobContainerClient);
        when(blobContainerClient.getBlobClient(anyString())).thenReturn(blobClient);
        doNothing().when(blobClient).upload(any(InputStream.class));

        service.generateAcknowledgements();

        assertThat(registration.isAcknowledged()).isTrue();
        assertThat(registration.getAcknowledgementFileName()).isEqualTo("vp000359_35_99991165_ack.xml");
        assertThat(registration.getRetryCount()).isEqualTo(6);
        assertThat(logAppender.list).filteredOn(event -> event.getLevel() == Level.ERROR).isEmpty();

        verify(repository).saveAll(List.of(registration));
        verify(xmlService, times(1)).write(eq(List.of(registration)), any(OutputStream.class));
        verify(blobServiceClient).getBlobContainerClient(anyString());
        verify(blobContainerClient).getBlobClient(anyString());
        verify(blobClient).upload(any(InputStream.class));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 5})
    void generateAcknowledgements_waitsForWholeGroupToBePublished(int retryCount) {
        final VpfpoRegistrationEntity published = registration();
        final VpfpoRegistrationEntity pending = registration();

        pending.setRegistrationStatus(VpfpoRegistrationStatus.SUBMITTED);
        pending.setDefendantAccountId(null);
        pending.setRetryCount(retryCount);

        when(repository.findAllByAcknowledgedFalse()).thenReturn(List.of(published, pending));

        service.generateAcknowledgements();

        assertThat(published.isAcknowledged()).isFalse();
        assertThat(pending.isAcknowledged()).isFalse();
        assertThat(pending.getRetryCount()).isEqualTo(retryCount);
        assertThat(logAppender.list).filteredOn(event -> event.getLevel() == Level.ERROR).isEmpty();

        verify(repository, never()).saveAll(any());
        verify(blobServiceClient, never()).getBlobContainerClient(anyString());
        verify(xmlService, never()).write(any(), any());
    }

    @ParameterizedTest
    @ValueSource(ints = {6, 7})
    void generateAcknowledgements_alertsOnBlockedGroupAndSendsReadyGroup(int retryCount) {
        final VpfpoRegistrationEntity published = registration();
        final VpfpoRegistrationEntity failed = registration();

        failed.setVpfpoRegistrationId(43L);
        failed.setRegistrationStatus(VpfpoRegistrationStatus.PUBLISHING_FAILED);
        failed.setDefendantAccountId(null);
        failed.setRetryCount(retryCount);
        VpfpoRegistrationEntity ready = registration();
        ready.setVpfpoRegistrationId(44L);
        ready.setInterfaceFile(InterfaceFileEntity.builder().fileName("vp000360_35_99991165_frc.xml").build());

        when(repository.findAllByAcknowledgedFalse()).thenReturn(List.of(published, failed, ready));
        when(transactionManager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        when(blobServiceClient.getBlobContainerClient(anyString())).thenReturn(blobContainerClient);
        when(blobContainerClient.getBlobClient(anyString())).thenReturn(blobClient);
        doNothing().when(blobClient).upload(any(InputStream.class));

        service.generateAcknowledgements();

        assertThat(logAppender.list).filteredOn(event -> event.getLevel() == Level.ERROR)
            .extracting(ILoggingEvent::getFormattedMessage)
            .singleElement().asString()
            .contains("registrationId=43", "fileGen=000359", "ctoCode=35", "ljaCode=1165",
                "status=PUBLISHING_FAILED", "retryCount=" + retryCount);
        assertThat(published.isAcknowledged()).isFalse();
        assertThat(failed.isAcknowledged()).isFalse();
        assertThat(failed.getAcknowledgementFileName()).isNull();
        assertThat(failed.getRetryCount()).isEqualTo(retryCount);
        assertThat(ready.isAcknowledged()).isTrue();
        assertThat(ready.getAcknowledgementFileName()).isEqualTo("vp000360_35_99991165_ack.xml");
        verify(repository).saveAll(List.of(ready));
        verify(xmlService).write(eq(List.of(ready)), any(OutputStream.class));
        verify(blobContainerClient).getBlobClient("vp000360_35_99991165_ack.xml");
    }

    @Test
    void generateAcknowledgements_fileGenNotFoundThrowsException() {
        var registration = registration();
        registration.setInterfaceFile(InterfaceFileEntity.builder().fileName("invalid_filename.xml").build());

        when(repository.findAllByAcknowledgedFalse()).thenReturn(List.of(registration));

        assertThatThrownBy(() -> service.generateAcknowledgements())
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Cannot extract file_gen from filename: invalid_filename.xml");
    }

    private static VpfpoRegistrationEntity registration() {
        return VpfpoRegistrationEntity.builder()
            .vpfpoRegistrationId(42L)
            .registrationStatus(VpfpoRegistrationStatus.PUBLISHED)
            .ljaCode((short) 1165)
            .ctoCode(35)
            .tickerNumber("F10100145")
            .defendantAccountId(123L)
            .interfaceFile(InterfaceFileEntity.builder().fileName("vp000359_35_99991165_frc.xml").build())
            .build();
    }
}
