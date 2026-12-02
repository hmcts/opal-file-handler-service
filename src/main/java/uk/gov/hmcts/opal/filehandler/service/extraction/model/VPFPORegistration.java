package uk.gov.hmcts.opal.filehandler.service.extraction.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.math.BigDecimal;
import java.util.List;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.annotation.JsonNaming;

@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
@SuppressWarnings("checkstyle:AbbreviationAsWordInName")
public record VPFPORegistration(
    Short businessUnitId,
    String accountType,
    String source,
    Account account,
    Snapshot accountSnapshot
) {

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Account(
        String accountType,
        String originatorName,
        String prosecutorCaseReference,
        Defendant defendant,
        List<Offence> offences,
        FixedPenaltyTicketDetail fpTicketDetail
    ) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Offence(String offenceId, List<Imposition> impositions) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Imposition(BigDecimal amountImposed) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record FixedPenaltyTicketDetail(
        String endorsable,
        String authorityForRegistration,
        String fpDateOfIssue,
        String timeOfOffence,
        String placeOfOffence,
        String ntoNthNumber,
        String fpDrivingLicenceNumber
    ) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Defendant(
        String title,
        String forenames,
        String surname,
        String companyName,
        String dob,
        @JsonProperty("address_line_1") String addressLine1,
        @JsonProperty("address_line_2") String addressLine2,
        @JsonProperty("address_line_3") String addressLine3,
        @JsonProperty("address_line_4") String addressLine4,
        @JsonProperty("address_line_5") String addressLine5,
        String postcode,
        String gender,
        DebtorDetail debtorDetail
    ) {
    }

    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record DebtorDetail(String vehicleRegistrationMark) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonNaming(PropertyNamingStrategies.SnakeCaseStrategy.class)
    public record Snapshot(String defendantName, String dateOfBirth, String accountType, String ljaCode) {
    }
}
