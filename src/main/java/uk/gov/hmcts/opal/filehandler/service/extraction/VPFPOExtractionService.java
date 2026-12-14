package uk.gov.hmcts.opal.filehandler.service.extraction;

import java.io.InputStream;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import uk.gov.hmcts.opal.filehandler.entity.InterfaceFileEntity;
import uk.gov.hmcts.opal.filehandler.generated.vpfpo.RegistrationMessage;
import uk.gov.hmcts.opal.filehandler.mapper.VPFPORegistrationMapper;
import uk.gov.hmcts.opal.filehandler.service.extraction.model.VPFPORegistration;
import uk.gov.hmcts.opal.filehandler.util.XmlSchemaUnmarshalService;

@Service
@RequiredArgsConstructor
@SuppressWarnings("checkstyle:AbbreviationAsWordInName")
public class VPFPOExtractionService implements ExtractionService<VPFPORegistration> {

    private static final String SCHEMA = "xsd/DCA-Libra-FixedPenaltyProxySchema-v0-3c.xsd";

    private final XmlSchemaUnmarshalService xmlSchemaUnmarshalService;
    private final Clock clock;
    private final VPFPORegistrationMapper registrationMapper;

    @Override
    public List<VPFPORegistration> extractStandardData(InterfaceFileEntity sourceInterfaceFile,
                                                       InputStream fileContents) {
        if (fileContents == null) {
            throw new IllegalArgumentException("VPFPO file contents are required");
        }

        RegistrationMessage message = xmlSchemaUnmarshalService.unmarshal(
            fileContents, RegistrationMessage.class, SCHEMA, "VPFPO file");

        LocalDate today = LocalDate.now(clock);
        return message.getRegistration().stream()
            .map(registration -> registrationMapper.toRegistration(registration, today))
            .toList();
    }
}
