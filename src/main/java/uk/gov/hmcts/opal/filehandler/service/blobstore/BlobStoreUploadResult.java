package uk.gov.hmcts.opal.filehandler.service.blobstore;

import java.util.UUID;

public record BlobStoreUploadResult(UUID filestoreUuid, String checksum) {
}
