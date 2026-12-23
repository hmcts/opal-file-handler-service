package uk.gov.hmcts.opal.filehandler.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.opal.filehandler.config.AllPayOutBaisFileProcessorConfiguration;
import uk.gov.hmcts.opal.filehandler.entity.Domain;
import uk.gov.hmcts.opal.filehandler.entity.Interface;
import uk.gov.hmcts.opal.filehandler.entity.InterfaceFileEntity;
import uk.gov.hmcts.opal.filehandler.entity.Status;
import uk.gov.hmcts.opal.filehandler.entity.Type;
import uk.gov.hmcts.opal.filehandler.repository.InterfaceFilesRepository;
import uk.gov.hmcts.opal.filehandler.service.generation.AllPayOutFileGenerator;
import uk.gov.hmcts.opal.filehandler.service.generation.AllPaySourceJsonFileGenerator;
import uk.gov.hmcts.opal.filehandler.service.pdpl.AllPayOutPdplLoggingService;
import uk.gov.hmcts.opal.filehandler.service.queue.messages.PaymentCardRequestDto;
import uk.gov.hmcts.opal.filehandler.service.queue.messages.PaymentCardRequestsDto;
import uk.gov.hmcts.opal.filehandler.util.BaisSftpClient;

@ExtendWith(MockitoExtension.class)
public class AllPayOutFileProcessorServiceTest {
    @Mock
    private AllPayOutBaisFileProcessorConfiguration config;
    @Mock
    private InterfaceFileProcessorService interfaceFileProcessorService;
    @Mock
    private AllPayOutFileGenerator allPayOutFileGenerator;
    @Mock
    private AllPaySourceJsonFileGenerator sourceJsonFileGenerator;
    @Mock
    private AllPayOutPdplLoggingService pdplLoggingService;
    @Mock
    private BaisSftpClient baisSftpClient;
    @Mock
    private InterfaceFilesRepository repository;
    @Spy
    private Clock clock = Clock.fixed(Instant.parse("2026-08-01T10:15:30Z"), ZoneOffset.UTC);

    @InjectMocks
    private AllPayOutFileProcessorService service;

    private static final Long INTERFACE_JOB_ID = 1000L;
    private static final Long TRANSFORMED_INTERFACE_FILE_ID = 500L;
    private static final String CONTAINER_NAME = "allpay-out";
    private static final String SFTP_USERNAME = "allpay-user";
    private static final short BUSINESS_UNIT_ID_1 = 10;
    private static final short BUSINESS_UNIT_ID_2 = 20;
    private static final int DEBTOR_PARTY_ID_1 = 800;
    private static final int DEBTOR_PARTY_ID_2 = 900;
    private static final long CREATOR_ID = -1;

    @BeforeEach
    void beforeEach() {
    }

    @Test
    void shouldCorrectlyProcessRequests() throws Exception {
        // Arrange
        PaymentCardRequestDto cardRequest1 = PaymentCardRequestDto.builder()
            .businessUnitId(BUSINESS_UNIT_ID_1)
            .allpayClientCode("AP11")
            .accountNumber("123456789")
            .debtorPartyId(DEBTOR_PARTY_ID_1)
            .debtorTitleInitials("Mrs T")
            .debtorAssociationType("Defendant")
            .debtorName("Smith")
            .nameOnCard("Mrs T Smith")
            .addressLine1("123 Some Street")
            .postcode("ST1 1ST")
            .build();

        PaymentCardRequestDto cardRequest2 = PaymentCardRequestDto.builder()
            .businessUnitId(BUSINESS_UNIT_ID_2)
            .allpayClientCode("AP22")
            .accountNumber("223456789")
            .debtorPartyId(DEBTOR_PARTY_ID_2)
            .debtorTitleInitials("Mr R")
            .debtorName("Johnson")
            .debtorAssociationType("Parent/Guardian")
            .nameOnCard("Mr R Johnson")
            .addressLine1("223 Another Street")
            .postcode("ST22 2ST")
            .build();

        PaymentCardRequestsDto cardRequests = new PaymentCardRequestsDto(
            INTERFACE_JOB_ID, Domain.FINES, List.of(cardRequest1, cardRequest2));

        when(config.getContainerName()).thenReturn(CONTAINER_NAME);
        when(config.getSftpUsername()).thenReturn(SFTP_USERNAME);

        byte[] rawSourceJson = new byte[]{1,1};
        byte[] rawTransformedFile = new byte[]{2,2};
        when(sourceJsonFileGenerator.generate(cardRequests)).thenReturn(rawSourceJson);
        when(allPayOutFileGenerator.generate(cardRequests)).thenReturn(rawTransformedFile);

        when(repository.existsByOpalDomainAndDomainInterfaceJobId(Domain.FINES, INTERFACE_JOB_ID))
            .thenReturn(false);

        LocalDateTime createdDateTime = LocalDateTime.now(clock);
        String fileName = "NC_HMCS20260801.2";
        InterfaceFileEntity existingFileToday = mock(InterfaceFileEntity.class);
        when(existingFileToday.getFileName()).thenReturn("NC_HMCS20260801.1");
        when(existingFileToday.getCreatedDatetime()).thenReturn(createdDateTime);
        when(repository.findFirstByTargetOrderByCreatedDatetimeDesc(Interface.ALLPAY_OUT))
            .thenReturn(Optional.of(existingFileToday));

        InterfaceFileEntity injestedSourceJsonFile = InterfaceFileEntity.builder()
            .opalDomain(Domain.FINES)
            .fileName(fileName)
            .build();
        when(interfaceFileProcessorService.ingestFile(fileName, rawSourceJson, Interface.OPAL,
            Interface.ALLPAY_OUT, Type.SOURCE_JSON, Domain.FINES, CONTAINER_NAME, CREATOR_ID,
            ProcessingFailurePolicy.PROPAGATE)).thenReturn(injestedSourceJsonFile);

        InterfaceFileEntity injestedTransformedFile = mock(InterfaceFileEntity.class);
        when(injestedTransformedFile.getInterfaceFileId()).thenReturn(TRANSFORMED_INTERFACE_FILE_ID);
        when(injestedTransformedFile.getCreatedBy()).thenReturn(CREATOR_ID);
        when(interfaceFileProcessorService.ingestFile(fileName, rawTransformedFile, Interface.OPAL,
            Interface.ALLPAY_OUT, Type.TRANSFORMED, Domain.FINES, CONTAINER_NAME, CREATOR_ID,
            ProcessingFailurePolicy.PROPAGATE)).thenReturn(injestedTransformedFile);

        // Act
        service.process(cardRequests);

        // Assert
        assertThat(injestedSourceJsonFile.getDomainInterfaceJobId()).isEqualTo(INTERFACE_JOB_ID);
        assertThat(injestedSourceJsonFile.getStatus()).isEqualTo(Status.SUCCESS);
        assertThat(injestedSourceJsonFile.getBusinessUnitId())
            .containsExactlyInAnyOrder(BUSINESS_UNIT_ID_1, BUSINESS_UNIT_ID_2);

        verify(injestedTransformedFile, times(1)).setStatus(Status.SUCCESS);
        verify(injestedTransformedFile, times(1)).setDomainInterfaceJobId(INTERFACE_JOB_ID);
        verify(injestedTransformedFile, times(1))
            .setBusinessUnitId(injestedSourceJsonFile.getBusinessUnitId());
        verify(injestedTransformedFile, times(1))
            .setRelatedInterfaceFile(injestedSourceJsonFile);

        verify(pdplLoggingService, times(1))
            .logPdpl(TRANSFORMED_INTERFACE_FILE_ID, CREATOR_ID, cardRequests);
        verify(baisSftpClient, times(1))
            .uploadFile(SFTP_USERNAME, fileName, rawTransformedFile);
    }

    @Test
    void shouldExitIfDuplicateExists() throws Exception {
        // Arrange
        PaymentCardRequestDto cardRequest1 = PaymentCardRequestDto.builder()
            .businessUnitId(BUSINESS_UNIT_ID_1)
            .allpayClientCode("AP11")
            .accountNumber("123456789")
            .debtorPartyId(DEBTOR_PARTY_ID_1)
            .debtorTitleInitials("Mrs T")
            .debtorAssociationType("Defendant")
            .debtorName("Smith")
            .nameOnCard("Mrs T Smith")
            .addressLine1("123 Some Street")
            .postcode("ST1 1ST")
            .build();

        PaymentCardRequestDto cardRequest2 = PaymentCardRequestDto.builder()
            .businessUnitId(BUSINESS_UNIT_ID_2)
            .allpayClientCode("AP22")
            .accountNumber("223456789")
            .debtorPartyId(DEBTOR_PARTY_ID_2)
            .debtorTitleInitials("Mr R")
            .debtorName("Johnson")
            .debtorAssociationType("Parent/Guardian")
            .nameOnCard("Mr R Johnson")
            .addressLine1("223 Another Street")
            .postcode("ST22 2ST")
            .build();

        PaymentCardRequestsDto cardRequests = new PaymentCardRequestsDto(
            INTERFACE_JOB_ID, Domain.FINES, List.of(cardRequest1, cardRequest2));

        when(repository.existsByOpalDomainAndDomainInterfaceJobId(Domain.FINES, INTERFACE_JOB_ID))
            .thenReturn(true);

        // Act
        service.process(cardRequests);

        // Assert
        verifyNoInteractions(sourceJsonFileGenerator);
        verifyNoInteractions(allPayOutFileGenerator);
        verifyNoInteractions(interfaceFileProcessorService);
        verifyNoInteractions(pdplLoggingService);
        verifyNoInteractions(baisSftpClient);
    }
}
