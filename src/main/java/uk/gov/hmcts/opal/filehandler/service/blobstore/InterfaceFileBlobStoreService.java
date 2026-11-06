package uk.gov.hmcts.opal.filehandler.service.blobstore;

import com.azure.core.util.BinaryData;
import com.azure.storage.blob.BlobClient;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobServiceClient;
import java.io.InputStream;
import java.util.HexFormat;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import uk.gov.hmcts.common.exceptions.standard.ServiceUnavailableException;
import uk.gov.hmcts.opal.filehandler.exception.BlobChecksumValidationException;
import uk.gov.hmcts.opal.filehandler.exception.BlobNotFoundException;
import uk.gov.hmcts.opal.filehandler.exception.BlobStorageContainerNotFoundException;
import uk.gov.hmcts.opal.filehandler.exception.BlobUploadException;
import uk.gov.hmcts.opal.filehandler.service.ProcessingFailurePolicy;

@Service
@Slf4j(topic = "opal.InterfaceFilesBlobStoreService")
@AllArgsConstructor
public class InterfaceFileBlobStoreService {

    private final BlobServiceClient blobServiceClient;

    public void uploadXmlFile(String fileName, String containerName, byte[] xml) {
        getBlobContainerClient(containerName).getBlobClient(fileName).upload(BinaryData.fromBytes(xml), true);
    }

    public void uploadBaisFile(UUID fileUuid, String containerName, InputStream stream, String expectedChecksum,
        ProcessingFailurePolicy failurePolicy) {
        BlobClient blobClient = blobServiceClient
            .getBlobContainerClient(containerName)
            .getBlobClient(fileUuid.toString());

        if (failurePolicy == ProcessingFailurePolicy.PROPAGATE) {
            registerRollbackCleanup(blobClient, fileUuid, containerName);
        }

        try {
            blobClient.upload(stream);
        } catch (RuntimeException exception) {
            deleteFailedUpload(blobClient, exception);
            throw new BlobUploadException(fileUuid, containerName, exception);
        }

        try {
            validateChecksum(blobClient, fileUuid, expectedChecksum);
        } catch (BlobChecksumValidationException exception) {
            deleteFailedUpload(blobClient, exception);
            throw exception;
        }
    }

    private void registerRollbackCleanup(BlobClient blobClient, UUID fileUuid, String containerName) {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            throw new IllegalStateException("Rollback cleanup requires an active database transaction");
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) {
                    try {
                        blobClient.deleteIfExists();
                    } catch (RuntimeException exception) {
                        log.error("Rollback cleanup failed for filestoreUuid={} container={}",
                            fileUuid, containerName, exception);
                    }
                } else if (status == STATUS_UNKNOWN) {
                    log.error("Transaction outcome unknown for filestoreUuid={} container={}; reconciliation required",
                        fileUuid, containerName);
                }
            }
        });
    }

    private void validateChecksum(BlobClient blobClient, UUID filestoreUuid, String expectedChecksum) {
        byte[] actualMd5 = blobClient.getProperties().getContentMd5();
        String actualChecksum = actualMd5 == null ? null : HexFormat.of().formatHex(actualMd5);

        if (!expectedChecksum.equalsIgnoreCase(actualChecksum)) {
            throw new BlobChecksumValidationException(
                filestoreUuid, expectedChecksum, actualChecksum);
        }
    }

    private void deleteFailedUpload(BlobClient blobClient, RuntimeException uploadException) {
        try {
            blobClient.deleteIfExists();
        } catch (RuntimeException deletionException) {
            uploadException.addSuppressed(deletionException);
        }
    }

    protected BlobContainerClient getBlobContainerClient(String containerName) {
        BlobContainerClient container = blobServiceClient.getBlobContainerClient(containerName);
        if (!container.exists()) {
            throw new BlobStorageContainerNotFoundException(
                String.format("Blob container \"%s\" does not exist", containerName)
            );
        }
        return container;
    }

    protected BlobClient getBlobClient(BlobContainerClient blobContainerClient, String file) {
        BlobClient blob = blobContainerClient.getBlobClient(file);
        if (Boolean.FALSE.equals(blob.exists())) {
            return null;
        }
        return blob;
    }

    protected BinaryData getFileContents(BlobClient blob) {
        return blob.downloadContent();
    }

    public BinaryData fetchInterfaceFile(long interfaceFileId,UUID fileUUID, String containerName) {
        BlobContainerClient container = getBlobContainerClient(containerName);
        BlobClient blob = getBlobClient(container, fileUUID.toString());
        if (blob == null) {
            throw new BlobNotFoundException(String.format("Expected interface file id: %d to exist in blobstore "
                    + "container: \"%s\" with name \"%s\" but this could not be located.",
                interfaceFileId, containerName, fileUUID));
        }

        return getFileContents(blob);
    }

    public boolean deleteBlob(UUID filestoreUuid, String containerName) {
        try {
            return blobServiceClient.getBlobContainerClient(containerName)
                .getBlobClient(filestoreUuid.toString())
                .deleteIfExists();
        } catch (Exception e) {
            String msg = String.format("Failed to delete filestoreUuid: %s from container: %s",
                filestoreUuid, containerName);
            log.error(msg, e);
            throw new ServiceUnavailableException("Azure blob storage error", msg, e);
        }
    }
}
