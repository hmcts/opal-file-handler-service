package uk.gov.hmcts.opal.filehandler.service.queue;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import jakarta.jms.JMSException;
import jakarta.jms.TextMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import uk.gov.hmcts.opal.filehandler.dto.AntCsvFileProcessorQueueMessage;
import uk.gov.hmcts.opal.filehandler.service.AntCsvFileProcessingService;

@ExtendWith(MockitoExtension.class)
public class AntCsvFileProcessorQueueListenerTest {

    private static final String PUBLISHED_JSON = "";

    @Mock
    private ObjectMapper mapper;

    @Mock
    private AntCsvFileProcessingService service;

    @Mock
    private TextMessage message;

    @Mock
    private AntCsvFileProcessorQueueMessage payload;

    @InjectMocks
    private  AntCsvFileProcessorQueueListener listener;

    @Test
    void onMessage_passesPayloadToConsumerService() throws JMSException {
        when(message.getText()).thenReturn(PUBLISHED_JSON);
        when(mapper.readValue(PUBLISHED_JSON, AntCsvFileProcessorQueueMessage.class)).thenReturn(payload);

        listener.onMessage(message);

        verify(service, times(1)).consume(payload);
        verify(message, times(1)).acknowledge();
    }

    @Test
    void onMessage_handlesJsonDecodingException() throws JMSException {
        when(message.getText()).thenReturn(PUBLISHED_JSON);
        when(mapper.readValue(PUBLISHED_JSON, AntCsvFileProcessorQueueMessage.class))
            .thenThrow(mock(JacksonException.class));

        var exc = assertThrows(IllegalArgumentException.class, () -> listener.onMessage(message));

        verify(service, never()).consume(any());
        verify(message, never()).acknowledge();

        assertThat(exc).hasMessageContaining("unable to parse ant csv file processor queue message payload");
    }
}
