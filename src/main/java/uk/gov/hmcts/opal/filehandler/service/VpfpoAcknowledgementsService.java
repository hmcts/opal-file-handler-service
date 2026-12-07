package uk.gov.hmcts.opal.filehandler.service;

import com.azure.storage.blob.BlobServiceClient;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import uk.gov.hmcts.opal.filehandler.entity.VpfpoRegistrationEntity;
import uk.gov.hmcts.opal.filehandler.entity.VpfpoRegistrationStatus;
import uk.gov.hmcts.opal.filehandler.repository.VpfpoRegistrationGroupKey;
import uk.gov.hmcts.opal.filehandler.repository.VpfpoRegistrationsRepository;

@Service
@Slf4j
@RequiredArgsConstructor
public class VpfpoAcknowledgementsService {

    private static final Pattern FILE_GEN_PATTERN = Pattern.compile("^.{2}(\\d{6})");

    private final BlobServiceClient blobServiceClient;
    private final VpfpoRegistrationsRepository vpfpoRegistrationsRepository;
    private final TransactionTemplate transactionTemplate;
    private final VpfpoAcknowledgementXmlService acknowledgementXmlService;

    @Value("${opal.acknowledgements.container-name}")
    private String containerName;

    public void generateAcknowledgements() {
        Map<VpfpoRegistrationGroupKey, List<VpfpoRegistrationEntity>> groupsReadyToSend = groupRegistrations()
            .entrySet().stream()
            .filter(entry -> groupReadyToSend(entry.getValue()))
            .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));

        for (var entry : groupsReadyToSend.entrySet()) {
            VpfpoRegistrationGroupKey key = entry.getKey();
            String filename = String.format("vp%s_%02d_9999%04d_ack.xml", key.fileGen(), key.ctoCode(), key.ljaCode());

            ByteArrayOutputStream output = new ByteArrayOutputStream();
            acknowledgementXmlService.write(entry.getValue(), output);

            blobServiceClient.getBlobContainerClient(containerName)
                    .getBlobClient(filename)
                    .upload(new ByteArrayInputStream(output.toByteArray()));

            transactionTemplate.executeWithoutResult(transactionStatus -> {
                updateRegistrations(entry.getValue(), filename);
                vpfpoRegistrationsRepository.saveAll(entry.getValue());
            });
        }
    }

    private Map<VpfpoRegistrationGroupKey, List<VpfpoRegistrationEntity>> groupRegistrations() {
        List<VpfpoRegistrationEntity> registrations = vpfpoRegistrationsRepository.findAllByAcknowledgedFalse();

        return registrations.stream().collect(Collectors.groupingBy(registration -> {
            String fileName = registration.getInterfaceFile().getFileName();
            Matcher matcher = FILE_GEN_PATTERN.matcher(fileName);

            if (!matcher.find()) {
                throw new IllegalArgumentException("Cannot extract file_gen from filename: " + fileName);
            }

            return new VpfpoRegistrationGroupKey(matcher.group(1), registration.getCtoCode(),
                registration.getLjaCode());
        }));
    }

    private boolean groupReadyToSend(List<VpfpoRegistrationEntity> registrations) {
        return registrations.stream().allMatch(registration ->
            VpfpoRegistrationStatus.PUBLISHED.equals(registration.getRegistrationStatus()));
    }

    private void updateRegistrations(List<VpfpoRegistrationEntity> registrations, String filename) {
        for (var registration : registrations) {
            registration.setAcknowledged(true);
            registration.setAcknowledgementFileName(filename);
        }
    }
}
