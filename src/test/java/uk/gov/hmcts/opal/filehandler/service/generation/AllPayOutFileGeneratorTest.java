package uk.gov.hmcts.opal.filehandler.service.generation;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.opal.filehandler.entity.Domain;
import uk.gov.hmcts.opal.filehandler.service.queue.messages.PaymentCardRequestDto;
import uk.gov.hmcts.opal.filehandler.service.queue.messages.PaymentCardRequestsDto;

@ExtendWith(MockitoExtension.class)
public class AllPayOutFileGeneratorTest {
    private final AllPayOutFileGenerator generator = new AllPayOutFileGeneratorImpl();

    @Test
    void shouldFormatFileCorrectly() {
        // Arrange
        PaymentCardRequestDto cardRequest1 = PaymentCardRequestDto.builder()
            .businessUnitId((short)10)
            .allpayClientCode("AP11")
            .accountNumber("123456789")
            .debtorTitleInitials("Mrs T")
            .debtorAssociationType("Defendant")
            .debtorName("Smith")
            .nameOnCard("Mrs T Smith")
            .addressLine1("123 Some Street")
            .addressLine2("Some Town")
            .addressLine3("Essex")
            .addressLine4(null)
            .postcode("ST1 1ST")
            .build();

        PaymentCardRequestDto cardRequest2 = PaymentCardRequestDto.builder()
            .businessUnitId((short)20)
            .allpayClientCode("AP22")
            .accountNumber("223456789")
            .debtorTitleInitials("Mr R")
            .debtorName("Brownsworth")
            .debtorAssociationType("Defendant")
            .nameOnCard("Mr R Brownsworth")
            .addressLine1("223 Another Street")
            .addressLine2("Another Town")
            .addressLine3("Kent")
            .addressLine4("United Kingdom")
            .postcode("ST22 2ST")
            .build();

        PaymentCardRequestsDto cardRequests = new PaymentCardRequestsDto(1111L,
            Domain.FINES,
            List.of(cardRequest1, cardRequest2));

        // Act
        byte[] rawFile = generator.generate(cardRequests);

        // Assert
        String file = new String(rawFile);
        assertThat(file).hasLineCount(2);
        String[] lines = file.split(System.lineSeparator());

        String line1 = lines[0];
        assertThat(line1).hasSize(254);
        assertThat(line1.substring(0, 4)).isEqualTo(cardRequest1.allpayClientCode());
        assertThat(line1.substring(4, 13)).isEqualTo(cardRequest1.accountNumber());
        assertThat(line1.substring(13, 20)).isBlank();
        assertThat(line1.substring(20, 25)).isEqualTo(cardRequest1.debtorTitleInitials());
        assertThat(line1.substring(25, 40)).isBlank();
        assertThat(line1.substring(40, 45)).isEqualTo(cardRequest1.debtorName());
        assertThat(line1.substring(45, 59)).isBlank();
        assertThat(line1.substring(59, 70)).isEqualTo(cardRequest1.nameOnCard());
        assertThat(line1.substring(70, 86)).isBlank();
        assertThat(line1.substring(86, 101)).isEqualTo(cardRequest1.addressLine1());
        assertThat(line1.substring(101, 126)).isBlank();
        assertThat(line1.substring(126, 135)).isEqualTo(cardRequest1.addressLine2());
        assertThat(line1.substring(135, 166)).isBlank();
        assertThat(line1.substring(166, 171)).isEqualTo(cardRequest1.addressLine3());
        assertThat(line1.substring(171, 206)).isBlank();
        assertThat(line1.substring(206, 246)).isBlank();
        assertThat(line1.substring(246, 253)).isEqualTo(cardRequest1.postcode());
        assertThat(line1.substring(253, 254)).isBlank();

        String line2 = lines[1];
        assertThat(line2).hasSize(254);
        assertThat(line2.substring(0, 4)).isEqualTo(cardRequest2.allpayClientCode());
        assertThat(line2.substring(4, 13)).isEqualTo(cardRequest2.accountNumber());
        assertThat(line2.substring(13, 20)).isBlank();
        assertThat(line2.substring(20, 24)).isEqualTo(cardRequest2.debtorTitleInitials());
        assertThat(line2.substring(24, 40)).isBlank();
        assertThat(line2.substring(40, 51)).isEqualTo(cardRequest2.debtorName());
        assertThat(line2.substring(51, 59)).isBlank();
        assertThat(line2.substring(59, 75)).isEqualTo(cardRequest2.nameOnCard());
        assertThat(line2.substring(75, 86)).isBlank();
        assertThat(line2.substring(86, 104)).isEqualTo(cardRequest2.addressLine1());
        assertThat(line2.substring(104, 126)).isBlank();
        assertThat(line2.substring(126, 138)).isEqualTo(cardRequest2.addressLine2());
        assertThat(line2.substring(138, 166)).isBlank();
        assertThat(line2.substring(166, 170)).isEqualTo(cardRequest2.addressLine3());
        assertThat(line2.substring(170, 206)).isBlank();
        assertThat(line2.substring(206, 220)).isEqualTo(cardRequest2.addressLine4());
        assertThat(line2.substring(220, 246)).isBlank();
        assertThat(line2.substring(246, 254)).isEqualTo(cardRequest2.postcode());
        assertThat(line2.substring(254)).isBlank();
    }
}
