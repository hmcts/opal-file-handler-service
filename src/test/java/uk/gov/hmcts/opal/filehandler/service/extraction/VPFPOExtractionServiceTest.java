package uk.gov.hmcts.opal.filehandler.service.extraction;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import uk.gov.hmcts.opal.filehandler.entity.InterfaceFileEntity;
import uk.gov.hmcts.opal.filehandler.mapper.VPFPORegistrationMapper;
import uk.gov.hmcts.opal.filehandler.service.extraction.model.VPFPORegistration;
import uk.gov.hmcts.opal.filehandler.testutil.StreamTestUtil;
import uk.gov.hmcts.opal.filehandler.util.XmlSchemaUnmarshalService;

@SuppressWarnings("checkstyle:AbbreviationAsWordInName")
@SpringJUnitConfig(VPFPOExtractionServiceTest.Config.class)
class VPFPOExtractionServiceTest {

    @Autowired
    private VPFPOExtractionService service;

    private final InterfaceFileEntity source = InterfaceFileEntity.builder().fileName("registrations.xml").build();
    private final JsonMapper mapper = JsonMapper.builder().build();

    @Test
    void extractStandardData_mapsRegistrationToDraftAccountShape() {
        List<VPFPORegistration> registrations = extract("""
            <Registration>
              <CTOCode>0520046</CTOCode>
              <PSACode>0102</PSACode>
              <TicketNumber>0001</TicketNumber>
              <OffenceCode>TH68001</OffenceCode>
              <Endorsable>no</Endorsable>
              <AuthorityForRegistration>A</AuthorityForRegistration>
              <OffenceDateStartDate>2010-11-17</OffenceDateStartDate>
              <OffenceTimeStartTime>00:01:00</OffenceTimeStartTime>
              <LocationOfOffence>Example Place</LocationOfOffence>
              <VehicleRegistrationMark>NV</VehicleRegistrationMark>
              <NTOdateNTHdate>2010-11-18</NTOdateNTHdate>
              <AmountForRegistration>100.11</AmountForRegistration>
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
            """);

        String expected = """
            [{
              "business_unit_id": 102,
              "account_type": "Fixed Penalty",
              "source": "VPFPO",
              "account": {
                "account_type": "Fixed Penalty",
                "originator_name": "0520046",
                "prosecutor_case_reference": "0001",
                "offences": [{"offence_id": "TH68001", "impositions": [{"amount_imposed": 100.11}]}],
                "fp_ticket_detail": {
                  "endorsable": "no",
                  "authority_for_registration": "A",
                  "fp_date_of_issue": "17/11/2010",
                  "time_of_offence": "00:01:00",
                  "place_of_offence": "Example Place",
                  "nto_nth_number": "2010-11-18"
                },
                "defendant": {
                  "title": "Mr",
                  "forenames": "Alex",
                  "surname": "Example",
                  "address_line_1": "1 Example Street",
                  "address_line_2": "Example Town",
                  "postcode": "AN1 1AA",
                  "gender": "M",
                  "debtor_detail": {"vehicle_registration_mark": "NV"}
                }
              },
              "account_snapshot": {
                "defendant_name": "Alex Example",
                "account_type": "Fixed Penalty",
                "lja_code": "0102"
              }
            }]
            """;

        assertThat(mapper.readTree(mapper.writeValueAsString(registrations))).isEqualTo(mapper.readTree(expected));
    }

    @Test
    void extractStandardData_mapsOptionalFieldsAndKeepsFileOrder() {
        List<VPFPORegistration> registrations = extract("""
            <Registration>
              <PSACode>0102</PSACode>
              <TicketNumber>0001</TicketNumber>
              <Endorsable>Y</Endorsable>
              <DrivingLicenceNumber>EXAMPLE</DrivingLicenceNumber>
              <OffenceTimeEndTime>12:30:00</OffenceTimeEndTime>
              <VictimSurcharge>0.00</VictimSurcharge>
              <Birthdate>1980-04-28</Birthdate>
              <PersonName>
                <PersonGivenName1> Alex </PersonGivenName1>
                <PersonGivenName2> </PersonGivenName2>
                <PersonGivenName3>Jamie</PersonGivenName3>
              </PersonName>
              <UnstructuredAddress>
                <AddressLine3>Line 3</AddressLine3>
                <AddressLine4>Line 4</AddressLine4>
                <AddressLine5>Line 5</AddressLine5>
              </UnstructuredAddress>
              <FreeText>Optional note</FreeText>
            </Registration>
            <Registration>
              <PSACode>0103</PSACode>
              <TicketNumber>0002</TicketNumber>
              <OrganisationName>Example Ltd</OrganisationName>
              <Gender> </Gender>
            </Registration>
            """);

        assertThat(registrations).extracting(item -> item.account().prosecutorCaseReference())
            .containsExactly("0001", "0002");
        VPFPORegistration person = registrations.getFirst();
        assertThat(person.account().defendant().forenames()).isEqualTo("Alex Jamie");
        assertThat(person.account().defendant().addressLine3()).isEqualTo("Line 3");
        assertThat(person.account().defendant().addressLine4()).isEqualTo("Line 4");
        assertThat(person.account().defendant().addressLine5()).isEqualTo("Line 5");
        assertThat(person.accountSnapshot().dateOfBirth()).isEqualTo("1980-04-28");
        assertThat(person.account().fpTicketDetail().fpDrivingLicenceNumber()).isEqualTo("EXAMPLE");
        assertThat(person.account().fpTicketDetail().endorsable()).isEqualTo("Y");

        VPFPORegistration organisation = registrations.getLast();
        assertThat(organisation.account().defendant().companyName()).isEqualTo("Example Ltd");
        assertThat(organisation.account().defendant().gender()).isNull();
        assertThat(organisation.accountSnapshot().defendantName()).isEqualTo("Example Ltd");

        JsonNode personJson = mapper.readTree(mapper.writeValueAsString(person));
        assertThat(personJson.at("/account/defendant/address_line_3").stringValue()).isEqualTo("Line 3");
        assertThat(personJson.at("/account/defendant/address_line_4").stringValue()).isEqualTo("Line 4");
        assertThat(personJson.at("/account/defendant/address_line_5").stringValue()).isEqualTo("Line 5");
        assertThat(personJson.at("/account/fp_ticket_detail/fp_driving_licence_number").stringValue())
            .isEqualTo("EXAMPLE");
        assertThat(personJson.at("/account_snapshot/date_of_birth").stringValue()).isEqualTo("1980-04-28");

        JsonNode companyJson = mapper.readTree(mapper.writeValueAsString(organisation));
        assertThat(companyJson.at("/account/defendant/company_name").stringValue()).isEqualTo("Example Ltd");
        assertThat(companyJson.at("/account/defendant/gender").isMissingNode()).isTrue();
        assertThat(companyJson.at("/account_snapshot/date_of_birth").isMissingNode()).isTrue();
    }

    @ParameterizedTest
    @CsvSource({
        "2024-02-29,29/02/2024",
        "2024-05-00,00/05/2024",
        "2024-00-00,00/00/2024",
        "2026-12-00,00/12/2026",
        "2026-12-02,02/12/2026"
    })
    void extractStandardData_formatsCompleteAndPartialOffenceDates(String date, String expected) {
        List<VPFPORegistration> registrations = extract("<Registration><OffenceDateStartDate>" + date
            + "</OffenceDateStartDate></Registration>");

        assertThat(registrations).singleElement().satisfies(registration ->
            assertThat(registration.account().fpTicketDetail().fpDateOfIssue()).isEqualTo(expected));
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "2023-02-29", "2024-02-30", "2024-00-17", "2024-13-00", "0000-12-02", "2026-12-03", "2027-00-00"
    })
    void extractStandardData_rejectsImpossibleOrFutureOffenceDates(String date) {
        assertThatThrownBy(() -> extract("<Registration><OffenceDateStartDate>" + date
            + "</OffenceDateStartDate></Registration>"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("VPFPO file contains an invalid offence date");
    }

    @ParameterizedTest
    @CsvSource({"0,U", "1,M", "6,F", "9,U", "2,2"})
    void extractStandardData_mapsKnownGenderCodesAndRetainsOtherCodes(String code, String expected) {
        assertThat(extract("<Registration><Gender>" + code + "</Gender></Registration>"))
            .singleElement().satisfies(registration ->
                assertThat(registration.account().defendant().gender()).isEqualTo(expected));
    }

    @Test
    void extractStandardData_preservesValuesNeededToRejectIndividualRegistrations() {
        List<VPFPORegistration> registrations = extract("""
            <Registration><PSACode>1022</PSACode><AmountForRegistration>10.25</AmountForRegistration></Registration>
            <Registration><PSACode>102A</PSACode><AmountForRegistration>0.00</AmountForRegistration></Registration>
            <Registration><AmountForRegistration>-1.25</AmountForRegistration></Registration>
            <Registration><OffenceCode>TH68001</OffenceCode></Registration>
            """);

        assertThat(registrations).hasSize(4);
        assertThat(registrations.get(1).businessUnitId()).isNull();
        assertThat(registrations.get(1).accountSnapshot().ljaCode()).isEqualTo("102A");
        assertThat(registrations.get(1).account().offences().getFirst().impositions().getFirst().amountImposed())
            .isEqualByComparingTo("0.00");
        assertThat(registrations.get(2).account().offences().getFirst().impositions().getFirst().amountImposed())
            .isEqualByComparingTo("-1.25");
        assertThat(registrations.getLast().account().offences().getFirst().impositions()).isEmpty();
    }

    @Test
    void extractStandardData_returnsEmptyListForEmptyMessage() {
        assertThat(extract("")).isEmpty();
    }

    @Test
    void extractStandardData_rejectsMissingStream() {
        assertThatThrownBy(() -> service.extractStandardData(source, null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("VPFPO file contents are required");
    }

    @Test
    void extractStandardData_reportsUnreadableStream() {
        assertThatThrownBy(() -> service.extractStandardData(source, StreamTestUtil.unreadableStream()))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("VPFPO file was not valid")
            .hasRootCauseMessage("Failed to read stream");
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "<Registration>",
        "<Unexpected/>",
        "<Registration><OffenceDateStartDate>17/11/2010</OffenceDateStartDate></Registration>",
        "<Registration><OffenceTimeStartTime>25:00:00</OffenceTimeStartTime></Registration>",
        "<Registration><AmountForRegistration>1,00</AmountForRegistration></Registration>",
        "<Registration><TicketNumber>0001</TicketNumber><TicketNumber>0002</TicketNumber></Registration>"
    })
    void extractStandardData_rejectsMalformedOrSchemaInvalidXml(String registrationXml) {
        String validFirst = "<Registration><PSACode>0102</PSACode><TicketNumber>0000</TicketNumber></Registration>";
        assertThatThrownBy(() -> extract(validFirst + registrationXml))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("VPFPO file was not valid");
    }

    @Test
    void extractStandardData_rejectsRegistrationMessageInWrongNamespace() {
        String xml = "<RegistrationMessage xmlns=\"urn:other\"><Registration/></RegistrationMessage>";

        assertThatThrownBy(() -> service.extractStandardData(source, StreamTestUtil.stream(xml)))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("VPFPO file was not valid");
    }

    @Test
    void extractStandardData_roundTripsPrefixedXmlAndExactAmountThroughJson() {
        String xml = """
            <libra:RegistrationMessage xmlns:libra="http://www.dca.gov.uk/xmlschemas/libra">
              <libra:Registration>
                <libra:PSACode> 0102 </libra:PSACode>
                <libra:TicketNumber>0001</libra:TicketNumber>
                <libra:AmountForRegistration>999999999999.99</libra:AmountForRegistration>
                <libra:OffenceTimeStartTime>01:02:03.456+02:00</libra:OffenceTimeStartTime>
              </libra:Registration>
            </libra:RegistrationMessage>
            """;

        VPFPORegistration registration = service.extractStandardData(source, StreamTestUtil.stream(xml)).getFirst();
        String json = mapper.writeValueAsString(registration);

        assertThat(mapper.readValue(json, VPFPORegistration.class)).isEqualTo(registration);
        assertThat(registration.accountSnapshot().ljaCode()).isEqualTo("0102");
        assertThat(registration.account().prosecutorCaseReference()).isEqualTo("0001");
        assertThat(registration.account().fpTicketDetail().timeOfOffence()).isEqualTo("01:02:03");
        assertThat(registration.account().offences().getFirst().impositions().getFirst().amountImposed())
            .isEqualByComparingTo("999999999999.99");
    }

    private List<VPFPORegistration> extract(String registrations) {
        String xml = """
            <RegistrationMessage xmlns="http://www.dca.gov.uk/xmlschemas/libra"
                Flow="RegistrationsForTheCourt" Interface="LibraFixedPenaltyOffice" SchemaVersion="0.3c">
            %s
            </RegistrationMessage>
            """.formatted(registrations);
        return service.extractStandardData(source, StreamTestUtil.stream(xml));
    }

    @TestConfiguration
    @ComponentScan(basePackageClasses = VPFPORegistrationMapper.class)
    @Import({VPFPOExtractionService.class, XmlSchemaUnmarshalService.class})
    static class Config {

        @Bean
        Clock clock() {
            return Clock.fixed(Instant.parse("2026-12-02T12:00:00Z"), ZoneOffset.UTC);
        }
    }
}
