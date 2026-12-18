package uk.gov.hmcts.opal.filehandler.service;

import java.io.IOException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uk.gov.hmcts.opal.filehandler.config.AllPayOutBaisFileProcessorConfiguration;
import uk.gov.hmcts.opal.filehandler.entity.Interface;
import uk.gov.hmcts.opal.filehandler.entity.InterfaceFileEntity;
import uk.gov.hmcts.opal.filehandler.entity.Status;
import uk.gov.hmcts.opal.filehandler.entity.Type;
import uk.gov.hmcts.opal.filehandler.repository.InterfaceFilesRepository;
import uk.gov.hmcts.opal.filehandler.service.generation.AllPayOutFileGenerator;
import uk.gov.hmcts.opal.filehandler.service.generation.AllPaySourceJsonFileGenerator;
import uk.gov.hmcts.opal.filehandler.service.pdpl.AllPayOutPdplLoggingService;
import uk.gov.hmcts.opal.filehandler.service.pdpl.request.LogAllPayOutPdplRequest;
import uk.gov.hmcts.opal.filehandler.service.pdpl.request.LogAllPayOutPdplRequest.AllPayDebtor;
import uk.gov.hmcts.opal.filehandler.service.queue.PaymentCardRequestQueueConsumer;
import uk.gov.hmcts.opal.filehandler.service.queue.messages.PaymentCardRequestDto;
import uk.gov.hmcts.opal.filehandler.service.queue.messages.PaymentCardRequestsDto;
import uk.gov.hmcts.opal.filehandler.util.BaisSftpClient;

@Service
@Slf4j(topic = "opal.AllPayOutFileProcessorService")
@AllArgsConstructor
public class AllPayOutFileProcessorService implements PaymentCardRequestQueueConsumer {
    private final AllPayOutBaisFileProcessorConfiguration config;
    private final InterfaceFileProcessorService interfaceFileProcessorService;
    private final AllPayOutFileGenerator allPayOutFileGenerator;
    private final AllPaySourceJsonFileGenerator sourceJsonFileGenerator;
    private final AllPayOutPdplLoggingService pdplLoggingService;
    private final BaisSftpClient baisSftpClient;
    private final InterfaceFilesRepository repository;
    private final Clock clock;

    private static final long OPAL_SYSTEM_USER_ID = -1L;

    @Override
    @Transactional
    public void process(PaymentCardRequestsDto cardRequests) {
        // TODO double check on whether specific exceptions need to be thrown for retry
        if(checkForDuplicates(cardRequests)) {
            return;
        }

        String fileName = generateFileName();
        InterfaceFileEntity sourceJson = createAndUploadSourceJsonFile(cardRequests, fileName);
        CreateAndUploadFileResult transformedFile = createAndUploadTransformedFile(cardRequests, sourceJson);
        logPdpl(transformedFile.interfaceFile().getInterfaceFileId(), cardRequests);
        uploadFileToBais(fileName, transformedFile.rawFile());
    }

    private void logPdpl(Long transformedInterfaceFileId, PaymentCardRequestsDto cardRequests)  {
        List<AllPayDebtor> debtors = cardRequests.paymentCardRequests().stream()
            .map(cardRequest ->
                new AllPayDebtor(cardRequest.debtorAssociationType(), cardRequest.debtorName()))
            .toList();

        pdplLoggingService.logPdpl(new LogAllPayOutPdplRequest(transformedInterfaceFileId, OPAL_SYSTEM_USER_ID, debtors));
    }

    private String generateFileName() {
        LocalDate today = LocalDateTime.now(clock).toLocalDate();
        Optional<InterfaceFileEntity> latestFileToday = repository
            .findFirstByTargetOrderByCreatedDatetimeDesc(Interface.ALLPAY_OUT)
            .filter(interfaceFile -> interfaceFile.getCreatedDatetime().toLocalDate().equals(today));

        int sequenceNumber = latestFileToday.isEmpty() ? 0 : getNextSequenceNumber(latestFileToday.get().getFileName());

        String fileName = String.format("NC_HMCS%s.%s", today.format(DateTimeFormatter.BASIC_ISO_DATE), sequenceNumber);
        log.info("Using new file name: {}", fileName);
        return fileName;
    }

    private CreateAndUploadFileResult createAndUploadTransformedFile(PaymentCardRequestsDto cardRequests,
        InterfaceFileEntity sourceFile) {

        try {
            byte[] allPayOutFile = allPayOutFileGenerator.generate(cardRequests);

            InterfaceFileEntity transformedFile = interfaceFileProcessorService.ingestFile(sourceFile.getFileName(),
                allPayOutFile,
                Interface.OPAL,
                Interface.ALLPAY_OUT,
                Type.TRANSFORMED_JSON,
                sourceFile.getOpalDomain(),
                config.getContainerName(),
                OPAL_SYSTEM_USER_ID,
                ProcessingFailurePolicy.PROPAGATE);

            transformedFile.setDomainInterfaceJobId(sourceFile.getDomainInterfaceJobId());
            transformedFile.setRelatedInterfaceFile(sourceFile);
            transformedFile.setBusinessUnitId(sourceFile.getBusinessUnitId());
            transformedFile.setStatus(Status.SUCCESS);

            return new CreateAndUploadFileResult(transformedFile, allPayOutFile);
        } catch (IOException e) {
            // TODO change exception type
            throw new RuntimeException("Failed to read file content for TRANSFORMED interface file creation ", e);
        }
    }

    private InterfaceFileEntity createAndUploadSourceJsonFile(PaymentCardRequestsDto cardRequests, String fileName) {
        try {
            byte[] json = sourceJsonFileGenerator.generate(cardRequests);

            Short[] businessUnitIds = cardRequests.paymentCardRequests().stream()
                .map(PaymentCardRequestDto::businessUnitId)
                .toArray(Short[]::new);

            InterfaceFileEntity sourceJson = interfaceFileProcessorService.ingestFile(fileName,
                json,
                Interface.OPAL,
                Interface.ALLPAY_OUT,
                Type.SOURCE_JSON,
                cardRequests.domain(),
                config.getContainerName(),
                OPAL_SYSTEM_USER_ID,
                ProcessingFailurePolicy.PROPAGATE);

            sourceJson.setDomainInterfaceJobId(cardRequests.finesInterfaceJobId());
            sourceJson.setBusinessUnitId(businessUnitIds);
            sourceJson.setStatus(Status.SUCCESS);
            return sourceJson;

        } catch (IOException e) {
            // TODO change exception type
            throw new RuntimeException("Failed to read file content for SOURCE_JSON interface file creation ", e);
        }
    }

    private int getNextSequenceNumber(String fileName) {
        try {
            log.info("Extracting next ALLPAY_OUT file sequence number from file name: {}", fileName);
            String suffix = fileName.split(".")[1];
            return Integer.parseInt(suffix) + 1;
        } catch (Exception e) {
            String msg = String.format("ALLPAY_OUT file name in incorrect format: %s", fileName);
            log.error(msg, e);
            throw new IllegalStateException(msg, e);
        }
    }

    private boolean checkForDuplicates(PaymentCardRequestsDto req) {
        boolean exists = repository.existsByOpalDomainAndDomainInterfaceJobId(req.domain(), req.finesInterfaceJobId());
        if(exists) {
            log.warn("Interface files already exist with domain: {}, interface job id: {}", req.domain(),
                req.finesInterfaceJobId());
        }
        return exists;
    }

    private void uploadFileToBais(String fileName, byte[] file) {
        baisSftpClient.uploadFile(config.getSftpUsername(), fileName, file);
    }

    private record CreateAndUploadFileResult(InterfaceFileEntity interfaceFile, byte[] rawFile){}
}
