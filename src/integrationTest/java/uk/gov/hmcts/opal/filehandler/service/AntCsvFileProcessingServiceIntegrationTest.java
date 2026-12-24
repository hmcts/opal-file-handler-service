package uk.gov.hmcts.opal.filehandler.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.azure.storage.blob.BlobServiceClient;
import com.azure.storage.blob.models.BlobItem;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Example;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.util.DigestUtils;
import uk.gov.hmcts.opal.filehandler.dto.AntCsvFileProcessorQueueMessage;
import uk.gov.hmcts.opal.filehandler.dto.AntCsvFileProcessorQueueMessage.AprRecords;
import uk.gov.hmcts.opal.filehandler.entity.Domain;
import uk.gov.hmcts.opal.filehandler.entity.Interface;
import uk.gov.hmcts.opal.filehandler.entity.InterfaceFileEntity;
import uk.gov.hmcts.opal.filehandler.entity.Status;
import uk.gov.hmcts.opal.filehandler.entity.Type;
import uk.gov.hmcts.opal.filehandler.repository.InterfaceFilesRepository;
import uk.gov.hmcts.opal.filehandler.support.AbstractIntegrationTest;

@ActiveProfiles("integration")
@TestPropertySource(properties = {
    "launchdarkly.default-flag-values.release-1c-banking-interfaces=true",
    "opal.file-handler-service.file-types.ant-csv.container-name=ant-csv"
})
@DisplayName("ANT CSV File Processing Service Integration Test")
public class AntCsvFileProcessingServiceIntegrationTest extends AbstractIntegrationTest {

    private static final String EXPECTED_SOURCE_JSON_FILENAME = "account_export_00120034_05032026.json";
    private static final String EXPECTED_EXTRACT_FILENAME = "account_export_00120034_05032026.CSV";
    private static final String EXPECTED_CSV_CONTENT =
        "00120034,000123,APR,009876,ACC,N,,01/03/2026,02/03/2026,A,OLD\r\n"
        + "00120034,\"APR,456\",APR,009877,ACC,Y,03/03/2026,01/03/2026,03/03/2026,A,NEW\r\n";

    @Autowired
    private AntCsvFileProcessingService processor;

    @Autowired
    private InterfaceFilesRepository repository;

    @Autowired
    private BlobServiceClient blobServiceClient;

    @TestBean(name = "clock", methodName = "fixedClock")
    private Clock clock;

    static Clock fixedClock() {
        return Clock.fixed(Instant.parse("2026-03-05T12:00:00Z"), ZoneOffset.UTC);
    }

    @Value("${opal.file-handler-service.file-types.ant-csv.container-name}")
    private String containerName;

    @BeforeEach
    void createBlobContainer() {
        repository.deleteAll();

        blobServiceClient.deleteBlobContainerIfExists(containerName);
        blobServiceClient.createBlobContainerIfNotExists(containerName);
    }

    @Test
    @DisplayName("Processing an ANT request stores the source JSON and transformed CSV")
    void processingRequestStoresSourceJsonAndTransformedCsv() {
        AntCsvFileProcessorQueueMessage request = validMessage(1144301L);

        processor.consume(request);

        List<InterfaceFileEntity> files = filesFor(request);
        assertFileRecords(files, request);
        assertBlobsMatchFiles(storedBlobs(), files);
        assertStoredContents(files, request);
    }

    @Test
    @DisplayName("Processing the same ANT request twice retains the original files and blobs")
    void duplicateRequestCompletesWithoutCreatingMoreFiles() {
        AntCsvFileProcessorQueueMessage request = validMessage(1144302L);
        processor.consume(request);

        List<InterfaceFileEntity> originalFiles = filesFor(request);
        assertFileRecords(originalFiles, request);

        var originalBlobs = storedBlobs();

        processor.consume(request);

        assertThat(filesFor(request))
            .usingRecursiveFieldByFieldElementComparatorOnFields("interfaceFileId", "type", "filestoreUuid")
            .containsExactlyInAnyOrderElementsOf(originalFiles);

        assertThat(storedBlobs()).isEqualTo(originalBlobs);
    }

    private List<InterfaceFileEntity> filesFor(AntCsvFileProcessorQueueMessage request) {
        return repository.findAll(Example.of(InterfaceFileEntity.builder()
            .opalDomain(request.getDomain()).domainInterfaceJobId(request.getFinesInterfaceJobId()).build()));
    }

    private static void assertFileRecords(List<InterfaceFileEntity> files, AntCsvFileProcessorQueueMessage request) {
        assertThat(files).extracting(InterfaceFileEntity::getType)
            .containsExactlyInAnyOrder(Type.SOURCE_JSON, Type.TRANSFORMED);

        assertThat(files).allSatisfy(file -> {
            assertThat(file.getSource()).isEqualTo(Interface.OPAL);
            assertThat(file.getTarget()).isEqualTo(Interface.ANT_CSV);
            assertThat(file.getBusinessUnitId()).containsExactly(request.getBusinessUnitId());
            assertThat(file.getStatus()).isEqualTo(Status.SUCCESS);
        });
    }

    private static void assertBlobsMatchFiles(Map<String, String> blobs, List<InterfaceFileEntity> files) {
        assertThat(blobs.keySet()).containsExactlyInAnyOrderElementsOf(
            files.stream().map(file -> file.getFilestoreUuid().toString()).toList());
    }

    private void assertStoredContents(List<InterfaceFileEntity> files, AntCsvFileProcessorQueueMessage request) {
        InterfaceFileEntity source = files.stream().filter(f -> f.getType() == Type.SOURCE_JSON).findFirst()
            .orElseThrow();
        InterfaceFileEntity csv = files.stream().filter(f -> f.getType() == Type.TRANSFORMED).findFirst()
            .orElseThrow();

        assertThat(source.getFileName()).isEqualTo(EXPECTED_SOURCE_JSON_FILENAME);
        assertStoredChecksum(source);

        assertThat(csv.getFileName()).isEqualTo(EXPECTED_EXTRACT_FILENAME);
        assertThat(csv.getRelatedInterfaceFile().getInterfaceFileId()).isEqualTo(source.getInterfaceFileId());

        assertThat(downloadBlob(csv)).isEqualTo(EXPECTED_CSV_CONTENT.getBytes(StandardCharsets.UTF_8));
        assertStoredChecksum(csv);
    }

    private static AntCsvFileProcessorQueueMessage validMessage(long jobId) {
        return new AntCsvFileProcessorQueueMessage(Domain.FINES, jobId,
            (short) 34, List.of(
                new AprRecords("00120034", "000123", "APR", "009876", "ACC", "N", null,
                    "01/03/2026", "02/03/2026", "A", "OLD"),
                new AprRecords("00120034", "APR,456", "APR", "009877", "ACC", "Y", "03/03/2026",
                    "01/03/2026", "03/03/2026", "A", "NEW")));
    }

    private Map<String, String> storedBlobs() {
        return blobServiceClient.getBlobContainerClient(containerName)
            .listBlobs()
            .stream()
            .collect(Collectors.toMap(BlobItem::getName, blob -> blob.getProperties().getETag()));
    }

    private byte[] downloadBlob(InterfaceFileEntity file) {
        return blobServiceClient.getBlobContainerClient(containerName)
            .getBlobClient(file.getFilestoreUuid().toString())
            .downloadContent()
            .toBytes();
    }

    private void assertStoredChecksum(InterfaceFileEntity file) {
        assertThat(file.getChecksum()).isEqualTo(DigestUtils.md5DigestAsHex(downloadBlob(file)));
    }
}
