package uk.gov.hmcts.opal.filehandler.service.queue;

import uk.gov.hmcts.opal.filehandler.dto.AntCsvFileProcessorQueueMessage;

public interface AntCsvFileProcessorQueueConsumer {
    void consume(AntCsvFileProcessorQueueMessage message);
}
