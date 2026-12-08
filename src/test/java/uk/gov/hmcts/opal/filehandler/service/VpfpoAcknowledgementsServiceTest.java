package uk.gov.hmcts.opal.filehandler.service;

import static org.assertj.core.api.Assertions.assertThat;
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
import java.io.InputStream;
import java.io.OutputStream;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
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

    @BeforeEach
    void setUp() {
        service = new VpfpoAcknowledgementsService(
            blobServiceClient,
            repository,
            new TransactionTemplate(transactionManager),
            xmlService);

        ReflectionTestUtils.setField(service, "containerName", "vpfpo-acknowledgements");
    }

    @Test
    void generateAcknowledgements_updatesRegistrationsAfterGeneration() {
        VpfpoRegistrationEntity registration = registration();

        when(repository.findAllByAcknowledgedFalse()).thenReturn(List.of(registration));
        when(transactionManager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        when(blobServiceClient.getBlobContainerClient(anyString())).thenReturn(blobContainerClient);
        when(blobContainerClient.getBlobClient(anyString())).thenReturn(blobClient);
        doNothing().when(blobClient).upload(any(InputStream.class));

        service.generateAcknowledgements();

        assertThat(registration.isAcknowledged()).isTrue();
        assertThat(registration.getAcknowledgementFileName()).isEqualTo("vp000359_35_99991165_ack.xml");

        verify(repository).saveAll(List.of(registration));
        verify(xmlService, times(1)).write(eq(List.of(registration)), any(OutputStream.class));
        verify(blobServiceClient).getBlobContainerClient(anyString());
        verify(blobContainerClient).getBlobClient(anyString());
        verify(blobClient).upload(any(InputStream.class));
    }

    @Test
    void generateAcknowledgements_waitsForWholeGroupToBePublished() {
        VpfpoRegistrationEntity published = registration();
        VpfpoRegistrationEntity pending = registration();

        pending.setRegistrationStatus(VpfpoRegistrationStatus.SUBMITTED);
        pending.setDefendantAccountId(null);

        when(repository.findAllByAcknowledgedFalse()).thenReturn(List.of(published, pending));

        service.generateAcknowledgements();

        assertThat(published.isAcknowledged()).isFalse();
        assertThat(pending.isAcknowledged()).isFalse();

        verify(repository, never()).saveAll(any());
        verify(blobServiceClient, never()).getBlobContainerClient(anyString());
        verify(xmlService, never()).write(any(), any());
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
