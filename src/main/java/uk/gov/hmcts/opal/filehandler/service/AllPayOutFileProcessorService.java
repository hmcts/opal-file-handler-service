package uk.gov.hmcts.opal.filehandler.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uk.gov.hmcts.opal.filehandler.entity.Interface;
import uk.gov.hmcts.opal.filehandler.entity.InterfaceFileEntity;
import uk.gov.hmcts.opal.filehandler.entity.Status;
import uk.gov.hmcts.opal.filehandler.entity.Type;
import uk.gov.hmcts.opal.filehandler.repository.InterfaceFilesRepository;
import uk.gov.hmcts.opal.filehandler.service.blobstore.AllPayBlobStoreService;
import uk.gov.hmcts.opal.filehandler.service.blobstore.BlobStoreUploadResult;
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
/**
 * Note this does not inherit from or reuse the existing extraction services due to the desired behaviour
 * being different for ALLPAY_OUT - for example on failure here we roll back the entire transaction and
 * exit, compared to processing of other files that sets the status to FAILED. Also in the case of duplicates
 * we exit, compared to writing rows in the database with a status of DUPLICATE.
 */
public class AllPayOutFileProcessorService implements PaymentCardRequestQueueConsumer {
    private final AllPayBlobStoreService blobStoreService;
    private final AllPayOutFileGenerator allPayOutFileGenerator;
    private final AllPaySourceJsonFileGenerator sourceJsonFileGenerator;
    private final AllPayOutPdplLoggingService pdplLoggingService;
    private final BaisSftpClient baisSftpClient;
    private final InterfaceFilesRepository repository;
    private final Clock clock;

    private static final long CREATOR_ID = -1L; // TODO what should this be ?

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
            .collect(Collectors.toUnmodifiableList());

        pdplLoggingService.logPdpl(new LogAllPayOutPdplRequest(transformedInterfaceFileId, CREATOR_ID, debtors));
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

        byte[] allPayOutFile = allPayOutFileGenerator.generate(cardRequests);
        BlobStoreUploadResult blobstoreResult = blobStoreService.uploadToBlobstore(allPayOutFile, Type.TRANSFORMED_JSON);

        InterfaceFileEntity transformedFile = InterfaceFileEntity.builder()
            .type(Type.TRANSFORMED_JSON)
            .fileName(sourceFile.getFileName())
            .domainInterfaceJobId(sourceFile.getDomainInterfaceJobId())
            .opalDomain(sourceFile.getOpalDomain())
            .status(Status.SUCCESS) // TODO is this right ?
            .checksum(blobstoreResult.checksum())
            .filestoreUuid(blobstoreResult.filestoreUuid())
            .businessUnitId(sourceFile.getBusinessUnitId())
            .source(sourceFile.getSource()) // TODO is this correct ?
            .target(sourceFile.getTarget()) // TODO is this correct?
            .relatedInterfaceFile(sourceFile)
            .createdBy(CREATOR_ID)
            .build();

        transformedFile = repository.save(transformedFile);
        return new CreateAndUploadFileResult(transformedFile, allPayOutFile);
    }

    private InterfaceFileEntity createAndUploadSourceJsonFile(PaymentCardRequestsDto cardRequests, String fileName) {
        byte[] json = sourceJsonFileGenerator.generate(cardRequests);
        BlobStoreUploadResult blobstoreResult = blobStoreService.uploadToBlobstore(json, Type.SOURCE_JSON);

        Short[] businessUnitIds = cardRequests.paymentCardRequests().stream()
            .map(PaymentCardRequestDto::businessUnitId)
            .toArray(Short[]::new);

        InterfaceFileEntity sourceJson = InterfaceFileEntity.builder()
            .type(Type.SOURCE_JSON)
            .fileName(fileName)
            .domainInterfaceJobId(cardRequests.finesInterfaceJobId())
            .opalDomain(cardRequests.domain())
            .status(Status.SUCCESS) // TODO is this right ?
            .checksum(blobstoreResult.checksum())
            .filestoreUuid(blobstoreResult.filestoreUuid())
            .businessUnitId(businessUnitIds)
            .source(Interface.OPAL) // TODO is this correct ?
            .target(Interface.ALLPAY_OUT) // TODO is this correct?
            .createdBy(CREATOR_ID)
            .build();

        return repository.save(sourceJson);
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
        // TODO SFTP user = Libra_Allpay_Upload
        baisSftpClient.uploadFile("TODO-user-name", fileName, file);
    }

    private record CreateAndUploadFileResult(InterfaceFileEntity interfaceFile, byte[] rawFile){}
}
