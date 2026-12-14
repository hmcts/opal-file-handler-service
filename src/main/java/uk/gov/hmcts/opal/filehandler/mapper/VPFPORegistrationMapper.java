package uk.gov.hmcts.opal.filehandler.mapper;

import java.math.BigDecimal;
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
import org.mapstruct.Context;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;
import org.mapstruct.ReportingPolicy;
import uk.gov.hmcts.opal.filehandler.generated.vpfpo.PersonName;
import uk.gov.hmcts.opal.filehandler.generated.vpfpo.Registration;
import uk.gov.hmcts.opal.filehandler.service.extraction.model.VPFPORegistration;
import uk.gov.hmcts.opal.filehandler.service.extraction.model.VPFPORegistration.Account;
import uk.gov.hmcts.opal.filehandler.service.extraction.model.VPFPORegistration.DebtorDetail;
import uk.gov.hmcts.opal.filehandler.service.extraction.model.VPFPORegistration.Defendant;
import uk.gov.hmcts.opal.filehandler.service.extraction.model.VPFPORegistration.FixedPenaltyTicketDetail;
import uk.gov.hmcts.opal.filehandler.service.extraction.model.VPFPORegistration.Imposition;
import uk.gov.hmcts.opal.filehandler.service.extraction.model.VPFPORegistration.Offence;
import uk.gov.hmcts.opal.filehandler.service.extraction.model.VPFPORegistration.Snapshot;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.ERROR)
@SuppressWarnings("checkstyle:AbbreviationAsWordInName")
public abstract class VPFPORegistrationMapper {

    private static final String ACCOUNT_TYPE = "Fixed Penalty";
    private static final Pattern PSA_CODE = Pattern.compile("[0-9]{4}");
    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");

    public VPFPORegistration toRegistration(Registration registration, LocalDate today) {
        String psaCode = registration.getPSACode();
        String ljaCode = psaCode == null ? null : psaCode.strip();
        Account account = toAccount(registration, today);
        return toRegistration(ljaCode, account, toSnapshot(account.defendant(), ljaCode));
    }

    @Mapping(target = "businessUnitId", source = "ljaCode", qualifiedByName = "toBusinessUnitId")
    @Mapping(target = "accountType", constant = ACCOUNT_TYPE)
    @Mapping(target = "source", constant = "VPFPO")
    protected abstract VPFPORegistration toRegistration(String ljaCode, Account account, Snapshot accountSnapshot);

    @Mapping(target = "accountType", constant = ACCOUNT_TYPE)
    @Mapping(target = "originatorName", source = "CTOCode")
    @Mapping(target = "prosecutorCaseReference", source = "ticketNumber")
    @Mapping(target = "defendant", source = "registration")
    @Mapping(target = "offences", source = "registration")
    @Mapping(target = "fpTicketDetail", source = "registration")
    protected abstract Account toAccount(Registration registration, @Context LocalDate today);

    @Mapping(target = "defendantName", source = "defendant", qualifiedByName = "toDefendantName")
    @Mapping(target = "dateOfBirth", source = "defendant.dob")
    @Mapping(target = "accountType", constant = ACCOUNT_TYPE)
    protected abstract Snapshot toSnapshot(Defendant defendant, String ljaCode);

    @Mapping(target = "title", source = "personName.personTitle")
    @Mapping(target = "forenames", source = "personName", qualifiedByName = "toForenames")
    @Mapping(target = "surname", source = "personName.personFamilyName")
    @Mapping(target = "companyName", source = "organisationName", qualifiedByName = "nullIfBlank")
    @Mapping(target = "dob", source = "birthdate", qualifiedByName = "toXmlDate")
    @Mapping(target = "addressLine1", source = "unstructuredAddress.addressLine1")
    @Mapping(target = "addressLine2", source = "unstructuredAddress.addressLine2")
    @Mapping(target = "addressLine3", source = "unstructuredAddress.addressLine3")
    @Mapping(target = "addressLine4", source = "unstructuredAddress.addressLine4")
    @Mapping(target = "addressLine5", source = "unstructuredAddress.addressLine5")
    @Mapping(target = "postcode", source = "unstructuredAddress.postCode")
    @Mapping(target = "gender", source = "gender", qualifiedByName = "mapGender")
    @Mapping(target = "debtorDetail", source = "vehicleRegistrationMark")
    protected abstract Defendant toDefendant(Registration registration);

    @Mapping(target = "fpDateOfIssue", source = "offenceDateStartDate", qualifiedByName = "formatOffenceDate")
    @Mapping(target = "timeOfOffence", source = "offenceTimeStartTime", qualifiedByName = "formatTime")
    @Mapping(target = "placeOfOffence", source = "locationOfOffence")
    @Mapping(target = "ntoNthNumber", source = "NTOdateNTHdate", qualifiedByName = "toXmlDate")
    @Mapping(target = "fpDrivingLicenceNumber", source = "drivingLicenceNumber")
    protected abstract FixedPenaltyTicketDetail toTicketDetail(Registration registration, @Context LocalDate today);

    @Mapping(target = "vehicleRegistrationMark", source = "vehicleRegistrationMark")
    protected abstract DebtorDetail toDebtorDetail(String vehicleRegistrationMark);

    @Named("toBusinessUnitId")
    protected Short toBusinessUnitId(String ljaCode) {
        return ljaCode != null && PSA_CODE.matcher(ljaCode).matches() ? Short.valueOf(ljaCode) : null;
    }

    @Named("toDefendantName")
    protected String toDefendantName(Defendant defendant) {
        return defendant.companyName() != null
            ? defendant.companyName() : joinNames(defendant.forenames(), defendant.surname());
    }

    @Named("toForenames")
    protected String toForenames(PersonName name) {
        return name == null ? null
            : joinNames(name.getPersonGivenName1(), name.getPersonGivenName2(), name.getPersonGivenName3());
    }

    protected List<Offence> toOffences(Registration registration) {
        String offenceCode = registration.getOffenceCode();
        BigDecimal amount = registration.getAmountForRegistration();
        List<Imposition> impositions = amount == null ? List.of() : List.of(new Imposition(amount));
        return offenceCode == null && amount == null ? List.of() : List.of(new Offence(offenceCode, impositions));
    }

    private String joinNames(String... names) {
        String joined = Stream.of(names)
            .filter(Objects::nonNull)
            .map(String::strip)
            .filter(part -> !part.isEmpty())
            .collect(Collectors.joining(" "));
        return nullIfBlank(joined);
    }

    @Named("nullIfBlank")
    protected String nullIfBlank(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    @Named("formatOffenceDate")
    protected String formatOffenceDate(String value, @Context LocalDate today) {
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

    @Named("formatTime")
    protected String formatTime(XMLGregorianCalendar time) {
        return time == null ? null
            : LocalTime.of(time.getHour(), time.getMinute(), time.getSecond()).format(TIME_FORMATTER);
    }

    @Named("toXmlDate")
    protected String toXmlDate(XMLGregorianCalendar date) {
        return date == null ? null : date.toXMLFormat();
    }

    @Named("mapGender")
    protected String mapGender(String gender) {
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
