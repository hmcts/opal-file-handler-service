package uk.gov.hmcts.opal.filehandler.service.generation;

import uk.gov.hmcts.opal.filehandler.service.queue.messages.PaymentCardRequestsDto;

public interface AllPaySourceJsonFileGenerator {
    byte[] generate(PaymentCardRequestsDto cardRequests);
}
