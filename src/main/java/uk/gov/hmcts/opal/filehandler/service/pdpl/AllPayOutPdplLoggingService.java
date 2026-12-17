package uk.gov.hmcts.opal.filehandler.service.pdpl;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import uk.gov.hmcts.opal.common.logging.LogUtil;
import uk.gov.hmcts.opal.filehandler.entity.PdplIdentifierType;
import uk.gov.hmcts.opal.filehandler.service.pdpl.request.LogAllPayOutPdplRequest;
import uk.gov.hmcts.opal.logging.integration.dto.ParticipantIdentifier;
import uk.gov.hmcts.opal.logging.integration.dto.PersonalDataProcessingCategory;
import uk.gov.hmcts.opal.logging.integration.dto.PersonalDataProcessingLogDetails;
import uk.gov.hmcts.opal.logging.integration.service.LoggingService;

@Service
@RequiredArgsConstructor
@Slf4j(topic = "opal.filehandler.AllPayOutPdplLoggingService")
public class AllPayOutPdplLoggingService {
    // TODO this could possibly be refactored to share code with the InterfaceFilesPdplLoggingService
    private final Clock clock;
    private final LoggingService loggingService;
    private static final String BUSINESS_IDENTIFIER = "ALLPAY OUT Interface file - upload";

    public void logPdpl(LogAllPayOutPdplRequest request) {
        ParticipantIdentifier recipient = ParticipantIdentifier.builder() // TODO what is this ?
            .identifier(null)
            .type(null)
            .build();

        ParticipantIdentifier createdBy = ParticipantIdentifier.builder()
            .identifier(request.getCreatorId().toString())
            .type(PdplIdentifierType.OPAL_USER_ID)
            .build();

        List<ParticipantIdentifier> individuals = new ArrayList<>();
        individuals.add(new ParticipantIdentifier(request.getInterfaceFileId().toString(),
                PdplIdentifierType.FILE_HANDLER_INTERFACE_FILE));

        List<ParticipantIdentifier> debtors = request.getDebtors().stream()
            .map(debtor -> new ParticipantIdentifier(debtor.getName(), debtor.getType()))
            .collect(Collectors.toUnmodifiableList());
        individuals.addAll(debtors);

        PersonalDataProcessingLogDetails logDetails = PersonalDataProcessingLogDetails.builder()
            .recipient(recipient)
            .businessIdentifier(BUSINESS_IDENTIFIER)
            .category(PersonalDataProcessingCategory.DISCLOSURE)
            .ipAddress(LogUtil.getIpAddress())
            .createdAt(OffsetDateTime.now(clock))
            .createdBy(createdBy)
            .individuals(individuals)
            .build();

        loggingService.personalDataAccessLogAsync(logDetails);
    }
}
