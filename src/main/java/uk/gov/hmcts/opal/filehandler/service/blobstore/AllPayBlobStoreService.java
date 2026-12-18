package uk.gov.hmcts.opal.filehandler.service.blobstore;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import uk.gov.hmcts.opal.filehandler.config.AllPayOutBaisFileProcessorConfiguration;
import uk.gov.hmcts.opal.filehandler.entity.Type;
import uk.gov.hmcts.opal.filehandler.service.ProcessingFailurePolicy;
import uk.gov.hmcts.opal.filehandler.util.StreamUtil;

@Service
@Slf4j(topic = "opal.AllPayBlobStoreClient")
@AllArgsConstructor
public class AllPayBlobStoreService {
    private final InterfaceFileBlobStoreService blobStoreService;
    private final AllPayOutBaisFileProcessorConfiguration config;

    public BlobStoreUploadResult uploadToBlobstore(byte[] file, Type type) {
        UUID filestoreUuid = UUID.randomUUID();
        InputStream fileInputStream = new ByteArrayInputStream(file);
        String checksum = calculateChecksum(fileInputStream, type);
        blobStoreService.uploadBaisFile(filestoreUuid, config.getContainerName(), fileInputStream, checksum,
            ProcessingFailurePolicy.PROPAGATE);
        return new BlobStoreUploadResult(filestoreUuid, checksum);
    }

    private String calculateChecksum(InputStream fileInputStream, Type type) {
        try {
            return StreamUtil.calculateChecksum(fileInputStream);
        } catch (IOException e) {
            throw new IllegalStateException(String.format("Unable to calculate %s checksum", type), e);
        }
    }
}
