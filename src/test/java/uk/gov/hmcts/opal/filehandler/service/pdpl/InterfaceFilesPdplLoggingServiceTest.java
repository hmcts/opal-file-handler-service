package uk.gov.hmcts.opal.filehandler.service.pdpl;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.opal.common.user.authorisation.model.UserStateV2;

@ExtendWith(MockitoExtension.class)
public class InterfaceFilesPdplLoggingServiceTest {
    @Mock
    private CommonPdplLoggingService commonPdplLoggingService;

    @InjectMocks
    private InterfaceFilesPdplLoggingService service;

    @Test
    void shouldPassCorrectParamsToCommonService() {
        // Act
        long interfaceId = 30L;
        long creatorId = 1123L;
        UserStateV2 userState = mock(UserStateV2.class);
        when(userState.getUserId()).thenReturn(creatorId);

        // Act
        service.logPdpl(interfaceId, userState);

        // Assert
        verify(commonPdplLoggingService).logPdpl(interfaceId, creatorId, "Interface file - download");
    }
}
