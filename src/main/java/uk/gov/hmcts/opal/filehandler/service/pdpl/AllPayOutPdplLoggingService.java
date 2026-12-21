package uk.gov.hmcts.opal.filehandler.service.pdpl;

import static uk.gov.hmcts.opal.filehandler.entity.Interface.ALLPAY_OUT;

import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import uk.gov.hmcts.opal.filehandler.entity.PdplIdentifierType;
import uk.gov.hmcts.opal.filehandler.service.pdpl.request.LogAllPayOutPdplRequest;
import uk.gov.hmcts.opal.logging.integration.dto.ParticipantIdentifier;

@Service
@RequiredArgsConstructor
@Slf4j(topic = "opal.filehandler.AllPayOutPdplLoggingService")
public class AllPayOutPdplLoggingService {
    private final CommonPdplLoggingService commonPdplLoggingService;
    private static final String BUSINESS_IDENTIFIER = ALLPAY_OUT + " Interface file - upload";


    public void logPdpl(LogAllPayOutPdplRequest request) {

        List<ParticipantIdentifier> debtors = request.debtors().stream()
            .map(debtor -> new ParticipantIdentifier(debtor.name(),
                debtor.type() == PdplIdentifierType.DEFENDANT.getType()
                    ? PdplIdentifierType.DEFENDANT : PdplIdentifierType.PARENT_GUARDIAN))
            .toList();

        commonPdplLoggingService.logPdpl(request.interfaceFileId(), request.creatorId(), BUSINESS_IDENTIFIER, debtors);
    }
}
