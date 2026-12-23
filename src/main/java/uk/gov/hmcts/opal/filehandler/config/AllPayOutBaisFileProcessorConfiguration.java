package uk.gov.hmcts.opal.filehandler.config;

import lombok.Getter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component("AllPayOutBaisFileProcessorConfiguration")
@ConfigurationProperties("opal.file-handler-service.file-types.allpay-out")
@Getter
public class AllPayOutBaisFileProcessorConfiguration {
    // TODO feature flag ?
    private String containerName;
    private String sftpUsername;
}
