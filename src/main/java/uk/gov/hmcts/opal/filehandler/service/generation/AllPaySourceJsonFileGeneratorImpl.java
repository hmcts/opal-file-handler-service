package uk.gov.hmcts.opal.filehandler.service.generation;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import uk.gov.hmcts.opal.filehandler.service.queue.messages.PaymentCardRequestsDto;

@Component
@RequiredArgsConstructor
@Slf4j(topic = "opal.AllPaySourceJsonFileGeneratorImpl")
public class AllPaySourceJsonFileGeneratorImpl implements AllPaySourceJsonFileGenerator {
    private final ObjectMapper objectMapper;

    @Override
    public byte[] generate(PaymentCardRequestsDto cardRequests) {
        try {
            return objectMapper.writeValueAsBytes(cardRequests);
        } catch (JsonProcessingException e) {
            log.error("Error generating AllPay SOURCE_JSON file", e);
            throw new IllegalArgumentException("Unable to convert card requests to SOURCE_JSON", e);
        }
    }
}
