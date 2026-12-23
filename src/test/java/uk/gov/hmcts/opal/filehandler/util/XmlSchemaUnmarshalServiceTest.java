package uk.gov.hmcts.opal.filehandler.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.xml.bind.UnmarshalException;
import org.junit.jupiter.api.Test;
import uk.gov.hmcts.opal.filehandler.generated.pacs.PacsTppSchedule;
import uk.gov.hmcts.opal.filehandler.generated.vpfpo.Registration;
import uk.gov.hmcts.opal.filehandler.generated.vpfpo.RegistrationMessage;
import uk.gov.hmcts.opal.filehandler.testutil.StreamTestUtil;

class XmlSchemaUnmarshalServiceTest {

    private static final String PACS_SCHEMA = "xsd/pacs-tpp-schedule-v0.0d.xsd";

    private final XmlSchemaUnmarshalService service = new XmlSchemaUnmarshalService();

    @Test
    void shouldUnmarshalValidXmlUsingSchema() {
        PacsTppSchedule schedule = service.unmarshal(
            StreamTestUtil.resourceStream("/fixtures/pacs-ttp/typical.xml"),
            PacsTppSchedule.class,
            PACS_SCHEMA,
            "PACS TTP file"
        );

        assertThat(schedule.getDocumentHeader().getCreditorID()).isEqualTo("0000031714");
        assertThat(schedule.getDocumentDetail()).hasSize(2);
    }

    @Test
    void shouldUnmarshalVpfpoRegistrationMessage() {
        String xml = """
            <RegistrationMessage xmlns="http://www.dca.gov.uk/xmlschemas/libra"
                Flow="RegistrationsForTheCourt" Interface="LibraFixedPenaltyOffice" SchemaVersion="0.3c">
              <Registration>
                <CTOCode>0520046</CTOCode>
                <PSACode>1022</PSACode>
                <TicketNumber>0001</TicketNumber>
                <OffenceCode>TH68001</OffenceCode>
                <Endorsable>no</Endorsable>
                <AuthorityForRegistration>A</AuthorityForRegistration>
                <OffenceDateStartDate>2010-11-17</OffenceDateStartDate>
                <OffenceTimeStartTime>00:01:00</OffenceTimeStartTime>
                <LocationOfOffence>Example Place</LocationOfOffence>
                <VehicleRegistrationMark>NV</VehicleRegistrationMark>
                <NTOdateNTHdate>2010-11-18</NTOdateNTHdate>
                <AmountForRegistration>100.00</AmountForRegistration>
                <PersonName>
                  <PersonTitle>Mr</PersonTitle>
                  <PersonGivenName1>Alex</PersonGivenName1>
                  <PersonFamilyName>Example</PersonFamilyName>
                </PersonName>
                <UnstructuredAddress>
                  <AddressLine1>1 Example Street</AddressLine1>
                  <AddressLine2>Example Town</AddressLine2>
                  <PostCode>AN1 1AA</PostCode>
                </UnstructuredAddress>
                <Gender>1</Gender>
              </Registration>
              <Registration>
                <TicketNumber>0002</TicketNumber>
                <VictimSurcharge>0.00</VictimSurcharge>
                <Birthdate>1980-04-28</Birthdate>
              </Registration>
            </RegistrationMessage>
            """;

        RegistrationMessage message = service.unmarshal(
            StreamTestUtil.stream(xml),
            RegistrationMessage.class,
            "xsd/DCA-Libra-FixedPenaltyProxySchema-v0-3c.xsd",
            "VPFPO file"
        );

        assertThat(message.getRegistration()).extracting(Registration::getTicketNumber).containsExactly("0001", "0002");
        Registration first = message.getRegistration().getFirst();
        assertThat(first.getCTOCode()).isEqualTo("0520046");
        assertThat(first.getAmountForRegistration()).isEqualByComparingTo("100.00");
        assertThat(first.getPersonName().getPersonGivenName1()).isEqualTo("Alex");
        assertThat(first.getUnstructuredAddress().getPostCode()).isEqualTo("AN1 1AA");
        assertThat(first.getBirthdate()).isNull();
        assertThat(message.getRegistration().getLast().getBirthdate().getYear()).isEqualTo(1980);
    }

    @Test
    void shouldRejectInvalidXml() {
        assertThatThrownBy(() -> service.unmarshal(
            StreamTestUtil.stream("<PacsTppSchedule>"),
            PacsTppSchedule.class,
            PACS_SCHEMA,
            "PACS TTP file"
        )).isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("PACS TTP file was not valid");
    }

    @Test
    void shouldRejectUnreadableXmlStream() {
        assertThatThrownBy(() -> service.unmarshal(
            StreamTestUtil.unreadableStream(),
            PacsTppSchedule.class,
            PACS_SCHEMA,
            "PACS TTP file"
        )).isInstanceOf(IllegalArgumentException.class)
            .hasCauseInstanceOf(UnmarshalException.class)
            .hasRootCauseMessage("Failed to read stream");
    }

    @Test
    void shouldRejectMissingSchemaResource() {
        assertThatThrownBy(() -> service.unmarshal(
            StreamTestUtil.resourceStream("/fixtures/pacs-ttp/typical.xml"),
            PacsTppSchedule.class,
            "xsd/missing-pacs-schema.xsd",
            "PACS TTP file"
        )).isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("XML schema resource could not be found: xsd/missing-pacs-schema.xsd");
    }

    @Test
    void shouldRejectXmlContainingDoctype() {
        assertThatThrownBy(() -> service.unmarshal(
            StreamTestUtil.stream("""
                <?xml version="1.0" encoding="UTF-8"?>
                <!DOCTYPE PacsTppSchedule [<!ENTITY test "test">]>
                <PacsTppSchedule xmlns="http://www.dwp.gsi.gov.uk/pacs"/>
                """),
            PacsTppSchedule.class,
            PACS_SCHEMA,
            "PACS TTP file"
        )).isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("PACS TTP file was not valid");
    }

    @Test
    void shouldRejectXmlThatDoesNotMatchSchema() {
        assertThatThrownBy(() -> service.unmarshal(
            StreamTestUtil.stream("""
                <?xml version="1.0" encoding="UTF-8"?>
                <NotPacs xmlns="http://www.dwp.gsi.gov.uk/pacs"/>
                """),
            PacsTppSchedule.class,
            PACS_SCHEMA,
            "PACS TTP file"
        )).isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("PACS TTP file was not valid");
    }
}
