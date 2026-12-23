package uk.gov.hmcts.opal.filehandler.service.queue;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.jms.TextMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import uk.gov.hmcts.opal.filehandler.service.queue.messages.PaymentCardRequestsDto;

@ExtendWith(MockitoExtension.class)
public class PaymentCardRequestQueueListenerTest {
    @Mock
    private ObjectMapper objectMapper;
    @Mock
    private PaymentCardRequestQueueConsumer consumer;
    @InjectMocks
    private PaymentCardRequestQueueListener listener;

    @Test
    void shouldOrchestrateCallsCorrectly() throws Exception {
        // Arrange
        String messageText = "{value:0}";
        TextMessage message = mock(TextMessage.class);
        PaymentCardRequestsDto cardRequests = mock(PaymentCardRequestsDto.class);

        when(message.getText()).thenReturn(messageText);
        when(objectMapper.readValue(messageText, PaymentCardRequestsDto.class)).thenReturn(cardRequests);

        // Act
        listener.onMessage(message);

        // Assert
        verify(consumer, times(1)).process(cardRequests);
    }

    @Test
    void shouldThrowIllegalArgumentExceptionOnFailedJsonParsing() throws Exception {
        // Arrange
        String messageText = "{value:0}";
        TextMessage message = mock(TextMessage.class);
        when(message.getText()).thenReturn(messageText);
        when(objectMapper.readValue(messageText, PaymentCardRequestsDto.class))
            .thenThrow(JsonProcessingException.class);

        // Act + Assert
        assertThatThrownBy(() -> listener.onMessage(message))
            .isInstanceOf(IllegalArgumentException.class)
            .hasRootCauseInstanceOf(JsonProcessingException.class);
        verifyNoInteractions(consumer);
    }
}
