package uk.gov.hmcts.opal.filehandler.service.queue;

import static jakarta.jms.Session.CLIENT_ACKNOWLEDGE;

import jakarta.jms.JMSException;
import jakarta.jms.JMSSessionMode;
import jakarta.jms.Message;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import uk.gov.hmcts.opal.filehandler.dto.AntCsvFileProcessorQueueMessage;
import uk.gov.hmcts.opal.filehandler.util.QueueUtil;

@Component
@RequiredArgsConstructor
@ConditionalOnExpression("'${opal.automated-task:}' == ''")
@Slf4j(topic = "opal.AntCsvFileProcessorQueueListener")
public class AntCsvFileProcessorQueueListener {

    private final AntCsvFileProcessorQueueConsumer consumer;
    private final ObjectMapper objectMapper;

    @JMSSessionMode(CLIENT_ACKNOWLEDGE)
    @JmsListener(destination = "${opal.common.service-bus.queues.ant-csv-file-processor-queue}",
        containerFactory = "opalFileHandlerConsumerConnectionFactory")
    public void onMessage(Message message) throws JMSException {
        consumer.consume(parse(message));
        message.acknowledge();
    }

    private AntCsvFileProcessorQueueMessage parse(Message message) {
        try {
            return objectMapper.readValue(QueueUtil.getMessageAsString(message), AntCsvFileProcessorQueueMessage.class);
        } catch (JacksonException | JMSException e) {
            throw new IllegalArgumentException("unable to parse ant csv file processor queue message payload", e);
        }
    }
}
