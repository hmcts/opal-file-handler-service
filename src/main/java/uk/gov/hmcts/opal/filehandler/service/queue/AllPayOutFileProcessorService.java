package uk.gov.hmcts.opal.filehandler.service.queue;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uk.gov.hmcts.opal.filehandler.entity.Interface;
import uk.gov.hmcts.opal.filehandler.entity.InterfaceFileEntity;
import uk.gov.hmcts.opal.filehandler.repository.InterfaceFilesRepository;
import uk.gov.hmcts.opal.filehandler.service.queue.messages.PaymentCardRequestsDto;

@Service
@Slf4j(topic = "opal.AllPayOutFileProcessorService")
@AllArgsConstructor
public class AllPayOutFileProcessorService {
    private final InterfaceFilesRepository repository;
    private final Clock clock;

    @Transactional
    void process(PaymentCardRequestsDto cardRequests) {
        if(checkForDuplicates(cardRequests)) {
            return;
        }
        String fileName = getNextFileName();
        log.info("Using new file name: {}", fileName);
    }

    private String getNextFileName() {
        LocalDate today = LocalDateTime.now(clock).toLocalDate();
        Optional<InterfaceFileEntity> latestFileToday = repository
            .findFirstByTargetOrderByCreatedDatetimeDesc(Interface.ALLPAY_OUT)
            .filter(interfaceFile -> interfaceFile.getCreatedDatetime().toLocalDate().equals(today));

        int sequenceNumber = latestFileToday.isEmpty() ? 0 : getNextSequenceNumber(latestFileToday.get().getFileName());

        return String.format("NC_HMCS%s.%s", today.format(DateTimeFormatter.BASIC_ISO_DATE), sequenceNumber);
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
}
