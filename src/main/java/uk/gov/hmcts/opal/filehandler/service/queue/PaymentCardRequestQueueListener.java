package uk.gov.hmcts.opal.filehandler.service.queue;

import static jakarta.jms.Session.CLIENT_ACKNOWLEDGE;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.jms.JMSException;
import jakarta.jms.JMSSessionMode;
import jakarta.jms.Message;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import uk.gov.hmcts.opal.filehandler.service.queue.messages.PaymentCardRequestsDto;
import uk.gov.hmcts.opal.filehandler.util.QueueUtil;

@Component
@RequiredArgsConstructor
@ConditionalOnExpression("'${opal.automated-task:}' == ''")
@Slf4j(topic = "PaymentCardRequestQueueListener")
public class PaymentCardRequestQueueListener {
    private final ObjectMapper objectMapper;
    private final PaymentCardRequestQueueConsumer consumer;

    @JmsListener(
        destination = "${opal.common.service-bus.queues.TODO}", // TODO populate this with correct value.
        containerFactory = "opalFileHandlerConsumerConnectionFactory"
    )
    @JMSSessionMode(CLIENT_ACKNOWLEDGE)
    public void onMessage(Message message) throws JMSException {
        String messagePayload = QueueUtil.getMessageAsString(message);
        PaymentCardRequestsDto cardRequests = parsePayload(messagePayload);
        consumer.process(cardRequests);
        message.acknowledge();
    }

    private PaymentCardRequestsDto parsePayload(String payload) {
        try {
            return objectMapper.readValue(payload, PaymentCardRequestsDto.class);
        } catch (JacksonException | JsonProcessingException ex) {
            log.error("Card Requests queue message parse failed", ex);
            throw new IllegalArgumentException("Unable to parse Acknowledgements message payload", ex);
        }
    }

}
