package uk.gov.hmcts.opal.filehandler.service.pdpl;

import static uk.gov.hmcts.opal.filehandler.entity.Interface.ALLPAY_OUT;

import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import uk.gov.hmcts.opal.filehandler.entity.PdplIdentifierType;
import uk.gov.hmcts.opal.filehandler.service.queue.messages.PaymentCardRequestsDto;
import uk.gov.hmcts.opal.logging.integration.dto.ParticipantIdentifier;

@Service
@RequiredArgsConstructor
@Slf4j(topic = "opal.filehandler.AllPayOutPdplLoggingService")
public class AllPayOutPdplLoggingService {
    private final CommonPdplLoggingService commonPdplLoggingService;
    private static final String BUSINESS_IDENTIFIER = ALLPAY_OUT + " Interface file - upload";


    public void logPdpl(Long interfaceFileId, Long creatorId, PaymentCardRequestsDto cardRequests) {

        List<ParticipantIdentifier> debtors = cardRequests.paymentCardRequests().stream()
            .map(cardRequest -> new ParticipantIdentifier(cardRequest.debtorName(),
                cardRequest.debtorAssociationType() == PdplIdentifierType.DEFENDANT.getType()
                    ? PdplIdentifierType.DEFENDANT : PdplIdentifierType.PARENT_GUARDIAN))
            .toList();

        commonPdplLoggingService.logPdpl(interfaceFileId, creatorId, BUSINESS_IDENTIFIER, debtors);
    }
}
