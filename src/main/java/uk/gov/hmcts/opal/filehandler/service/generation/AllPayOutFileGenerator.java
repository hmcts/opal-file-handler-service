package uk.gov.hmcts.opal.filehandler.service.generation;

import uk.gov.hmcts.opal.filehandler.service.queue.messages.PaymentCardRequestsDto;

public interface AllPayOutFileGenerator {
    byte[] generate(PaymentCardRequestsDto cardRequests);
}
