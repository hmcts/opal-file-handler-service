package uk.gov.hmcts.opal.filehandler.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Arrays;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import tools.jackson.databind.PropertyNamingStrategies.SnakeCaseStrategy;
import tools.jackson.databind.annotation.JsonDeserialize;
import tools.jackson.databind.annotation.JsonNaming;
import tools.jackson.databind.util.StdConverter;
import uk.gov.hmcts.opal.filehandler.entity.Domain;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonNaming(SnakeCaseStrategy.class)
public class AntCsvFileProcessorQueueMessage {

    @JsonProperty(value = "domain", required = true)
    @JsonDeserialize(converter = DomainConverter.class)
    private Domain domain;

    @JsonProperty("fines_interface_job_id")
    private Long finesInterfaceJobId;

    @JsonProperty("business_unit_id")
    private Short businessUnitId;

    @JsonProperty("alternate_payment_references")
    private List<AprRecords> alternatePaymentReferences;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonNaming(SnakeCaseStrategy.class)
    public static class AprRecords {
        @JsonProperty("accounting_division")
        private String accountingDivision;

        @JsonProperty("child_account_or_apr")
        private String childAccountOrApr;

        @JsonProperty("category")
        private String category;

        @JsonProperty("parent_account")
        private String parentAccount;

        @JsonProperty("parent_category")
        private String parentCategory;

        @JsonProperty("closed_status")
        private String closedStatus;

        @JsonProperty("date_close_status")
        private String dateCloseStatus;

        @JsonProperty("insert_date")
        private String insertDate;

        @JsonProperty("update_date")
        private String updateDate;

        @JsonProperty("status")
        private String status;

        @JsonProperty("relationship")
        private String relationship;
    }

    public static class DomainConverter extends StdConverter<uk.gov.hmcts.opal.common.user.authorisation.model.Domain,
        Domain> {

        @Override
        public Domain convert(uk.gov.hmcts.opal.common.user.authorisation.model.Domain commonDomain) {
            if (commonDomain == null) {
                throw new IllegalArgumentException("domain is null");
            }

            return Arrays.stream(Domain.values())
                .filter(domain -> commonDomain.equals(domain.toCommonDomain()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("unrecognised file handler domain: " + commonDomain));
        }
    }
}
