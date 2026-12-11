package uk.gov.hmcts.opal.filehandler.service.extraction;

import java.io.InputStream;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.xml.datatype.XMLGregorianCalendar;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import uk.gov.hmcts.opal.filehandler.entity.InterfaceFileEntity;
import uk.gov.hmcts.opal.filehandler.generated.vpfpo.PersonName;
import uk.gov.hmcts.opal.filehandler.generated.vpfpo.Registration;
import uk.gov.hmcts.opal.filehandler.generated.vpfpo.RegistrationMessage;
import uk.gov.hmcts.opal.filehandler.generated.vpfpo.UnstructuredAddress;
import uk.gov.hmcts.opal.filehandler.service.extraction.model.VPFPORegistration;
import uk.gov.hmcts.opal.filehandler.service.extraction.model.VPFPORegistration.Account;
import uk.gov.hmcts.opal.filehandler.service.extraction.model.VPFPORegistration.DebtorDetail;
import uk.gov.hmcts.opal.filehandler.service.extraction.model.VPFPORegistration.Defendant;
import uk.gov.hmcts.opal.filehandler.service.extraction.model.VPFPORegistration.FixedPenaltyTicketDetail;
import uk.gov.hmcts.opal.filehandler.service.extraction.model.VPFPORegistration.Imposition;
import uk.gov.hmcts.opal.filehandler.service.extraction.model.VPFPORegistration.Offence;
import uk.gov.hmcts.opal.filehandler.service.extraction.model.VPFPORegistration.Snapshot;
import uk.gov.hmcts.opal.filehandler.util.XmlSchemaUnmarshalService;

@Service
@RequiredArgsConstructor
@SuppressWarnings("checkstyle:AbbreviationAsWordInName")
public class VPFPOExtractionService implements ExtractionService<VPFPORegistration> {

    private static final String SCHEMA = "xsd/DCA-Libra-FixedPenaltyProxySchema-v0-3c.xsd";
    private static final String ACCOUNT_TYPE = "Fixed Penalty";
    private static final Pattern PSA_CODE = Pattern.compile("[0-9]{4}");
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final XmlSchemaUnmarshalService xmlSchemaUnmarshalService;
    private final Clock clock;

    @Override
    public List<VPFPORegistration> extractStandardData(InterfaceFileEntity sourceInterfaceFile,
                                                       InputStream fileContents) {
        if (fileContents == null) {
            throw new IllegalArgumentException("VPFPO file contents are required");
        }

        RegistrationMessage message = xmlSchemaUnmarshalService.unmarshal(
            fileContents, RegistrationMessage.class, SCHEMA, "VPFPO file");

        LocalDate today = LocalDate.now(clock);
        return message.getRegistration().stream()
            .map(registration -> mapRegistration(registration, today))
            .toList();
    }

    private VPFPORegistration mapRegistration(Registration registration, LocalDate today) {
        String psaCode = registration.getPSACode() == null ? null : registration.getPSACode().strip();
        Short businessUnitId = psaCode != null && PSA_CODE.matcher(psaCode).matches() ? Short.valueOf(psaCode) : null;
        Defendant defendant = mapDefendant(registration);
        FixedPenaltyTicketDetail ticket = new FixedPenaltyTicketDetail(
            registration.getEndorsable(),
            registration.getAuthorityForRegistration(),
            formatOffenceDate(registration.getOffenceDateStartDate(), today),
            formatTime(registration.getOffenceTimeStartTime()),
            registration.getLocationOfOffence(),
            toXmlDate(registration.getNTOdateNTHdate()),
            registration.getDrivingLicenceNumber());
        Account account = new Account(ACCOUNT_TYPE, registration.getCTOCode(), registration.getTicketNumber(),
                                      defendant, mapOffences(registration), ticket);
        String defendantName = defendant.companyName() != null
            ? defendant.companyName() : joinNames(defendant.forenames(), defendant.surname());
        Snapshot snapshot = new Snapshot(defendantName, defendant.dob(), ACCOUNT_TYPE, psaCode);

        return new VPFPORegistration(businessUnitId, ACCOUNT_TYPE, "VPFPO", account, snapshot);
    }

    private List<Offence> mapOffences(Registration registration) {
        String offenceCode = registration.getOffenceCode();
        BigDecimal amount = registration.getAmountForRegistration();
        List<Imposition> impositions = amount == null ? List.of() : List.of(new Imposition(amount));
        return offenceCode == null && amount == null ? List.of() : List.of(new Offence(offenceCode, impositions));
    }

    private Defendant mapDefendant(Registration registration) {
        PersonName name = registration.getPersonName();
        UnstructuredAddress address = registration.getUnstructuredAddress();
        String vehicleRegistrationMark = registration.getVehicleRegistrationMark();

        return new Defendant(
            name == null ? null : name.getPersonTitle(),
            name == null ? null : joinNames(name.getPersonGivenName1(), name.getPersonGivenName2(),
                                           name.getPersonGivenName3()),
            name == null ? null : name.getPersonFamilyName(),
            nullIfBlank(registration.getOrganisationName()),
            toXmlDate(registration.getBirthdate()),
            address == null ? null : address.getAddressLine1(),
            address == null ? null : address.getAddressLine2(),
            address == null ? null : address.getAddressLine3(),
            address == null ? null : address.getAddressLine4(),
            address == null ? null : address.getAddressLine5(),
            address == null ? null : address.getPostCode(),
            mapGender(registration.getGender()),
            vehicleRegistrationMark == null ? null : new DebtorDetail(vehicleRegistrationMark));
    }

    private String joinNames(String... names) {
        String joined = Stream.of(names)
            .filter(Objects::nonNull)
            .map(String::strip)
            .filter(part -> !part.isEmpty())
            .collect(Collectors.joining(" "));
        return nullIfBlank(joined);
    }

    private String nullIfBlank(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private String formatOffenceDate(String value, LocalDate today) {
        if (value == null) {
            return null;
        }

        // The XSD checks the lexical shape. Compare partial dates at the precision supplied.
        int year = Integer.parseInt(value.substring(0, 4));
        int month = Integer.parseInt(value.substring(5, 7));
        int day = Integer.parseInt(value.substring(8, 10));
        try {
            if (year == 0 || (month == 0 && day != 0)) {
                throw new DateTimeException("Invalid partial date");
            }
            LocalDate earliest = LocalDate.of(year, month == 0 ? 1 : month, day == 0 ? 1 : day);
            if (earliest.isAfter(today)) {
                throw new DateTimeException("Future offence date");
            }
        } catch (DateTimeException ex) {
            throw new IllegalArgumentException("VPFPO file contains an invalid offence date", ex);
        }

        return value.substring(8, 10) + "/" + value.substring(5, 7) + "/" + value.substring(0, 4);
    }

    private String formatTime(XMLGregorianCalendar time) {
        return time == null ? null
            : LocalTime.of(time.getHour(), time.getMinute(), time.getSecond()).format(TIME_FORMATTER);
    }

    private String toXmlDate(XMLGregorianCalendar date) {
        return date == null ? null : date.toXMLFormat();
    }

    private String mapGender(String gender) {
        String code = nullIfBlank(gender);
        return switch (code) {
            case null -> null;
            case "0", "9" -> "U";
            case "1" -> "M";
            case "6" -> "F";
            default -> code;
        };
    }
}
