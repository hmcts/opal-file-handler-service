package uk.gov.hmcts.opal.filehandler.service.queue.messages;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import uk.gov.hmcts.opal.filehandler.entity.Domain;

public record PaymentCardRequestsDto(
    @JsonProperty("fines_interface_job_id") Long finesInterfaceJobId,
    @JsonProperty("domain") Domain domain,
    @JsonProperty("payment_card_requests") List<PaymentCardRequestDto> paymentCardRequests) {
}
