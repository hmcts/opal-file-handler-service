package uk.gov.hmcts.opal.filehandler.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;
import uk.gov.hmcts.opal.filehandler.dto.AntCsvFileProcessorQueueMessage;
import uk.gov.hmcts.opal.filehandler.dto.AntCsvFileProcessorQueueMessage.AprRecords;
import uk.gov.hmcts.opal.filehandler.entity.Domain;
import uk.gov.hmcts.opal.filehandler.repository.InterfaceFilesRepository;
import uk.gov.hmcts.opal.filehandler.service.blobstore.InterfaceFileBlobStoreService;

@ExtendWith(MockitoExtension.class)
public class AntCsvFileProcessingServiceTest {

    @Mock
    private ObjectMapper objectMapper;

    @Mock
    private InterfaceFileBlobStoreService blobStoreService;

    @Mock
    private InterfaceFilesRepository repository;

    @Mock
    private TransactionTemplate transactionTemplate;

    @Mock
    private Clock clock;

    private AntCsvFileProcessingService service;

    @BeforeEach
    void setUp() {
        service = new AntCsvFileProcessingService(
            objectMapper, repository, blobStoreService, transactionTemplate, clock);
    }

    @Test
    void consume_earlyExitForDuplicate() {
        when(repository.existsByOpalDomainAndDomainInterfaceJobId(Domain.FINES, 1144301L))
            .thenReturn(true);

        service.consume(validMessage());

        verify(transactionTemplate, never()).executeWithoutResult(any());
        verify(blobStoreService, never()).uploadBaisFile(any(), any(), any(), any(), any());
    }

    private static AntCsvFileProcessorQueueMessage validMessage() {
        return new AntCsvFileProcessorQueueMessage(Domain.FINES, 1144301L,
            (short) 34, List.of(
                new AprRecords("00120034", "000123", "APR", "009876", "ACC", "N", null,
                    "01/03/2026", "02/03/2026", "A", "OLD"),
                new AprRecords("00120034", "APR,456", "APR", "009877", "ACC", "Y", "03/03/2026",
                    "01/03/2026", "03/03/2026", "A", "NEW")));
    }
}
