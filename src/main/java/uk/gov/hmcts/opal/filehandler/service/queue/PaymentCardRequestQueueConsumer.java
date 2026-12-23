package uk.gov.hmcts.opal.filehandler.service.queue;

import uk.gov.hmcts.opal.filehandler.service.queue.messages.PaymentCardRequestsDto;

public interface PaymentCardRequestQueueConsumer {
    void process(PaymentCardRequestsDto paymentCardRequests);
}
