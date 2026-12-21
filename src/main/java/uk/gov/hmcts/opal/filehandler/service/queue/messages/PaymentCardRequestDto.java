package uk.gov.hmcts.opal.filehandler.service.queue.messages;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;

@Builder
public record PaymentCardRequestDto(
    @JsonProperty("business_unit_id") Short businessUnitId,
    @JsonProperty("allpay_client_code") String allpayClientCode,
    @JsonProperty("account_number") String accountNumber,
    @JsonProperty("debtor_party_id") Integer debtorPartyId,
    @JsonProperty("debtor_association_type") String debtorAssociationType,
    @JsonProperty("debtor_title_initials") String debtorTitleInitials,
    @JsonProperty("debtor_name") String debtorName,
    @JsonProperty("name_on_card") String nameOnCard,
    @JsonProperty("address_line_1") String addressLine1,
    @JsonProperty("address_line_2") String addressLine2,
    @JsonProperty("address_line_3") String addressLine3,
    @JsonProperty("address_line_4") String addressLine4,
    @JsonProperty("postcode") String postcode
) {
}
