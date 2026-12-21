package uk.gov.hmcts.opal.filehandler.service.pdpl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import uk.gov.hmcts.opal.common.user.authorisation.model.UserStateV2;

@Service
@RequiredArgsConstructor
@Slf4j(topic = "opal.filehandler.InterfaceFilesPdplLoggingService")
public class InterfaceFilesPdplLoggingService {
    private final CommonPdplLoggingService commonPdplLoggingService;
    private static final String BUSINESS_IDENTIFIER = "Interface file - download";

    public void logPdpl(Long interfaceFileId, UserStateV2 userState) {
        commonPdplLoggingService.logPdpl(interfaceFileId, userState.getUserId(), BUSINESS_IDENTIFIER);
    }
}
