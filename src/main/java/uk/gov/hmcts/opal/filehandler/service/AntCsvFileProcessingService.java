package uk.gov.hmcts.opal.filehandler.service;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.DigestUtils;
import tools.jackson.databind.ObjectMapper;
import uk.gov.hmcts.opal.filehandler.dto.AntCsvFileProcessorQueueMessage;
import uk.gov.hmcts.opal.filehandler.entity.Interface;
import uk.gov.hmcts.opal.filehandler.entity.InterfaceFileEntity;
import uk.gov.hmcts.opal.filehandler.entity.Status;
import uk.gov.hmcts.opal.filehandler.entity.Type;
import uk.gov.hmcts.opal.filehandler.repository.InterfaceFilesRepository;
import uk.gov.hmcts.opal.filehandler.service.blobstore.InterfaceFileBlobStoreService;
import uk.gov.hmcts.opal.filehandler.service.queue.AntCsvFileProcessorQueueConsumer;

@Service
@RequiredArgsConstructor
@Slf4j(topic = "opal.AntCsvFileProcessingService")
public class AntCsvFileProcessingService implements AntCsvFileProcessorQueueConsumer {

    private static final long OPAL_SYSTEM_USER_ID = -1L;

    @Value("${opal.file-handler-service.file-types.ant-csv.container-name}")
    private String containerName;

    private final ObjectMapper objectMapper;
    private final InterfaceFilesRepository repository;
    private final InterfaceFileBlobStoreService blobStoreService;
    private final TransactionTemplate template;
    private final Clock clock;

    @Override
    public void consume(AntCsvFileProcessorQueueMessage message) {
        if (repository.existsByOpalDomainAndDomainInterfaceJobId(message.getDomain(),
            message.getFinesInterfaceJobId())) {
            log.info("duplicate");
            return;
        }

        String baseFilename = generateBaseFilename(message);

        template.executeWithoutResult(status -> {
            InterfaceFileEntity source = saveFile(Type.SOURCE_JSON, baseFilename + ".json", message,
                objectMapper.writeValueAsBytes(message), null);

            createExtract(baseFilename + ".CSV", message, source);
        });
    }

    private void createExtract(String filename, AntCsvFileProcessorQueueMessage message, InterfaceFileEntity source) {
        StringBuilder csv = new StringBuilder();

        message.getAlternatePaymentReferences().stream()
            .map(apr -> Stream.of(apr.getAccountingDivision(), apr.getChildAccountOrApr(), apr.getCategory(),
                apr.getParentAccount(), apr.getParentCategory(), apr.getClosedStatus(), apr.getDateCloseStatus(),
                apr.getInsertDate(), apr.getUpdateDate(), apr.getStatus(), apr.getRelationship())
                .map(AntCsvFileProcessingService::escapeCsvField)
                .collect(Collectors.joining(",")))
            .forEach(row -> csv.append(row).append("\r\n"));

        saveFile(Type.TRANSFORMED, filename, message, csv.toString().getBytes(StandardCharsets.UTF_8), source);
    }

    private static String escapeCsvField(String value) {
        if (value == null) {
            return "";
        }

        if (value.contains(",") || value.contains("\"") || value.contains("\r") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }

        return value;
    }

    private String generateBaseFilename(AntCsvFileProcessorQueueMessage message) {
        return String.format("account_export_%s_%s",
            message.getAlternatePaymentReferences().getFirst().getAccountingDivision(),
            DateTimeFormatter.ofPattern("ddMMyyyy").format(LocalDateTime.now(clock)));
    }

    @SuppressWarnings("java:S4790") // Used for checksum, not in a sensitive context
    private InterfaceFileEntity saveFile(Type type, String filename, AntCsvFileProcessorQueueMessage message,
                                         byte[] contents, InterfaceFileEntity source) {
        UUID uuid = UUID.randomUUID();
        String checksum = DigestUtils.md5DigestAsHex(contents);
        InterfaceFileEntity file = InterfaceFileEntity.builder()
            .type(type)
            .source(Interface.OPAL)
            .target(Interface.ANT_CSV)
            .opalDomain(message.getDomain())
            .domainInterfaceJobId(message.getFinesInterfaceJobId())
            .businessUnitId(new Short[]{message.getBusinessUnitId()})
            .relatedInterfaceFile(source)
            .checksum(checksum)
            .createdBy(OPAL_SYSTEM_USER_ID)
            .createdDatetime(LocalDateTime.now(clock))
            .status(Status.SUCCESS)
            .fileName(filename)
            .filestoreUuid(uuid)
            .build();
        InterfaceFileEntity saved = repository.save(file);
        blobStoreService.uploadBaisFile(uuid, containerName, new ByteArrayInputStream(contents), checksum,
            ProcessingFailurePolicy.PROPAGATE);
        return saved;
    }
}
