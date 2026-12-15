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
import uk.gov.hmcts.opal.filehandler.util.QueueUtil;

@Component
@RequiredArgsConstructor
@ConditionalOnExpression("'${opal.automated-task:}' == ''")
@Slf4j(topic = "opal.AcknowledgementsQueueListener")
public class AcknowledgementsQueueListener {
    private final AcknowledgementsQueueConsumer consumerService;
    private final ObjectMapper objectMapper;

    @JmsListener(
        destination = "${opal.common.service-bus.queues.acknowledgements}",
        containerFactory = "opalFileHandlerConsumerConnectionFactory"
    )
    @JMSSessionMode(CLIENT_ACKNOWLEDGE)
    public void onMessage(Message message) throws JMSException {
        String messagePayload = QueueUtil.getMessageAsString(message);
        consumerService.consume(parsePayload(messagePayload));
        message.acknowledge();
    }

    private AcknowledgementsQueueMessage parsePayload(String payload) {
        try {
            return objectMapper.readValue(payload, AcknowledgementsQueueMessage.class);
        } catch (JacksonException | JsonProcessingException ex) {
            log.error("Acknowledgements queue message parse failed", ex);
            throw new IllegalArgumentException("Unable to parse Acknowledgements message payload", ex);
        }
    }
}