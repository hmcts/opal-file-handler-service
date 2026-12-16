package uk.gov.hmcts.opal.filehandler.service.generation;

import java.util.List;
import uk.gov.hmcts.opal.filehandler.service.queue.messages.PaymentCardRequestDto;

public interface AllPayOutFileGenerator {
    byte[] generate(List<PaymentCardRequestDto> cardRequests);
}
