package uk.gov.hmcts.opal.filehandler.service.pdpl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.opal.filehandler.entity.Domain;
import uk.gov.hmcts.opal.filehandler.entity.PdplIdentifierType;
import uk.gov.hmcts.opal.filehandler.service.queue.messages.PaymentCardRequestDto;
import uk.gov.hmcts.opal.filehandler.service.queue.messages.PaymentCardRequestsDto;
import uk.gov.hmcts.opal.logging.integration.dto.ParticipantIdentifier;

@ExtendWith(MockitoExtension.class)
public class AllPayOutPdplLoggingServiceTest {

    @Mock
    private CommonPdplLoggingService commonPdplLoggingService;

    @InjectMocks
    private AllPayOutPdplLoggingService service;

    @Captor
    private ArgumentCaptor<List<ParticipantIdentifier>> participantIdentCaptor;

    @Test
    void shouldPassCorrectParamsToCommonService() {
        // Arrange
        PaymentCardRequestDto cardRequest1 = PaymentCardRequestDto.builder()
            .businessUnitId((short)10)
            .allpayClientCode("AP11")
            .accountNumber("123456789")
            .debtorPartyId(800)
            .debtorTitleInitials("Mrs T")
            .debtorAssociationType("Defendant")
            .debtorName("Smith")
            .nameOnCard("Mrs T Smith")
            .addressLine1("123 Some Street")
            .postcode("ST1 1ST")
            .build();

        PaymentCardRequestDto cardRequest2 = PaymentCardRequestDto.builder()
            .businessUnitId((short)20)
            .allpayClientCode("AP22")
            .accountNumber("223456789")
            .debtorPartyId(900)
            .debtorTitleInitials("Mr R")
            .debtorName("Johnson")
            .debtorAssociationType("Parent/Guardian")
            .nameOnCard("Mr R Johnson")
            .addressLine1("223 Another Street")
            .postcode("ST22 2ST")
            .build();

        PaymentCardRequestsDto cardRequests = new PaymentCardRequestsDto(1111L,
            Domain.FINES,
            List.of(cardRequest1, cardRequest2));

        long interfaceId = 20L;
        long creatorId = -1L;

        // Act
        service.logPdpl(interfaceId, creatorId, cardRequests);

        // Assert
        verify(commonPdplLoggingService).logPdpl(eq(interfaceId), eq(creatorId), eq("Interface file - upload"),
            participantIdentCaptor.capture());
        List<ParticipantIdentifier> participantIdentifiers = participantIdentCaptor.getValue();
        assertThat(participantIdentifiers).hasSize(2);
        assertThat(participantIdentifiers.getFirst().getType()).isEqualTo(PdplIdentifierType.DEFENDANT_PARTY_ID);
        assertThat(participantIdentifiers.getFirst().getIdentifier()).isEqualTo("800");
        assertThat(participantIdentifiers.getLast().getType()).isEqualTo(PdplIdentifierType.PARENT_GUARDIAN_PARTY_ID);
        assertThat(participantIdentifiers.getLast().getIdentifier()).isEqualTo("900");
    }
}
