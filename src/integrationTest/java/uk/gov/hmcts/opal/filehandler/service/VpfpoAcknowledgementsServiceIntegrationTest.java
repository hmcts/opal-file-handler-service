package uk.gov.hmcts.opal.filehandler.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobServiceClient;
import java.io.ByteArrayInputStream;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import javax.xml.parsers.DocumentBuilderFactory;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.test.context.ActiveProfiles;
import org.w3c.dom.NodeList;
import uk.gov.hmcts.opal.filehandler.entity.Domain;
import uk.gov.hmcts.opal.filehandler.entity.Interface;
import uk.gov.hmcts.opal.filehandler.entity.InterfaceFileEntity;
import uk.gov.hmcts.opal.filehandler.entity.Status;
import uk.gov.hmcts.opal.filehandler.entity.Type;
import uk.gov.hmcts.opal.filehandler.entity.VpfpoRegistrationEntity;
import uk.gov.hmcts.opal.filehandler.entity.VpfpoRegistrationStatus;
import uk.gov.hmcts.opal.filehandler.repository.InterfaceFilesRepository;
import uk.gov.hmcts.opal.filehandler.repository.VpfpoRegistrationsRepository;
import uk.gov.hmcts.opal.filehandler.support.AbstractIntegrationTest;

@ActiveProfiles("integration")
public class VpfpoAcknowledgementsServiceIntegrationTest extends AbstractIntegrationTest {

    private static final String FIRST_ACK = "vp000359_35_99991165_ack.xml";
    private static final String SECOND_ACK = "vp000360_35_99991165_ack.xml";
    private static final List<Long> REGISTRATION_IDS = List.of(1061501L, 1061502L, 1061503L, 1061504L);

    @Autowired
    private VpfpoAcknowledgementsService service;

    @Autowired
    private BlobServiceClient blobServiceClient;

    @Autowired
    private VpfpoRegistrationsRepository registrations;

    @Autowired
    private InterfaceFilesRepository interfaceFiles;

    @Value("${opal.acknowledgements.container-name}")
    private String containerName;

    private final List<Long> sourceFileIds = new ArrayList<>();
    private BlobContainerClient container;

    @BeforeEach
    void setUp() {
        container = blobServiceClient.createBlobContainerIfNotExists(containerName);
        InterfaceFileEntity first = sourceFile("vp000359_35_99991165_frc.xml");
        InterfaceFileEntity second = sourceFile("vp000360_35_99991165_frc.xml");
        registrations.saveAllAndFlush(List.of(
            registration(1061501L, first, "TICKET001", 101L),
            registration(1061502L, first, "TICKET002", 102L),
            registration(1061503L, second, "TICKET003", 103L),
            registration(1061504L, second, "TICKET004", 104L)));
    }

    @AfterEach
    void cleanUp() {
        registrations.deleteAllById(REGISTRATION_IDS);
        interfaceFiles.deleteAllById(sourceFileIds);
        if (container != null) {
            container.deleteIfExists();
        }
    }

    @Test
    void generateAcknowledgements_uploadsXmlAndUpdatesAllReadyGroups() throws Exception {
        service.generateAcknowledgements();

        assertThat(container.listBlobs()).extracting(blob -> blob.getName())
            .containsExactlyInAnyOrder(FIRST_ACK, SECOND_ACK);
        assertXml(FIRST_ACK, "TICKET001", "TICKET002");
        assertXml(SECOND_ACK, "TICKET003", "TICKET004");
        assertAcknowledged(1061501L, FIRST_ACK);
        assertAcknowledged(1061502L, FIRST_ACK);
        assertAcknowledged(1061503L, SECOND_ACK);
        assertAcknowledged(1061504L, SECOND_ACK);
    }

    @Test
    void generateAcknowledgements_skipsGroupWithUnpublishedRegistration() throws Exception {
        VpfpoRegistrationEntity pending = registrations.findById(1061504L).orElseThrow();
        pending.setRegistrationStatus(VpfpoRegistrationStatus.SUBMITTED);
        pending.setDefendantAccountId(null);
        registrations.saveAndFlush(pending);

        service.generateAcknowledgements();

        assertThat(container.listBlobs()).extracting(blob -> blob.getName()).containsExactly(FIRST_ACK);
        assertXml(FIRST_ACK, "TICKET001", "TICKET002");
        assertAcknowledged(1061501L, FIRST_ACK);
        assertAcknowledged(1061502L, FIRST_ACK);
        assertThat(registrations.findAllById(List.of(1061503L, 1061504L))).hasSize(2).allSatisfy(registration -> {
            assertThat(registration.isAcknowledged()).isFalse();
            assertThat(registration.getAcknowledgementFileName()).isNull();
        });
    }

    private void assertAcknowledged(long id, String filename) {
        VpfpoRegistrationEntity registration = registrations.findById(id).orElseThrow();
        assertThat(registration.isAcknowledged()).isTrue();
        assertThat(registration.getAcknowledgementFileName()).isEqualTo(filename);
    }

    private void assertXml(String filename, String... expectedTickets) throws Exception {
        byte[] xml = container.getBlobClient(filename).downloadContent().toBytes();
        NodeList tickets = DocumentBuilderFactory.newDefaultNSInstance().newDocumentBuilder()
            .parse(new ByteArrayInputStream(xml))
            .getElementsByTagNameNS("http://www.dca.gov.uk/xmlschemas/libra", "TicketNumber");
        assertThat(IntStream.range(0, tickets.getLength()).mapToObj(i -> tickets.item(i).getTextContent()).toList())
            .containsExactlyInAnyOrder(expectedTickets);
    }

    private InterfaceFileEntity sourceFile(String filename) {
        InterfaceFileEntity file = interfaceFiles.saveAndFlush(InterfaceFileEntity.builder()
            .source(Interface.OPAL).target(Interface.OPAL).type(Type.SOURCE_JSON).opalDomain(Domain.FILE_HANDLER)
            .fileName(filename).status(Status.SUCCESS).createdDatetime(LocalDateTime.now()).createdBy(-1L).build());
        sourceFileIds.add(file.getInterfaceFileId());
        return file;
    }

    private VpfpoRegistrationEntity registration(long id, InterfaceFileEntity file, String ticket, long accountId) {
        return VpfpoRegistrationEntity.builder()
            .vpfpoRegistrationId(id).interfaceFileId(file.getInterfaceFileId()).interfaceFile(file)
            .registrationStatus(VpfpoRegistrationStatus.PUBLISHED).ljaCode((short) 1165).ctoCode(35)
            .tickerNumber(ticket).defendantAccountId(accountId).build();
    }
}
