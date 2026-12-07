package uk.gov.hmcts.opal.filehandler.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.IntStream;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.stream.XMLStreamException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import uk.gov.hmcts.opal.filehandler.entity.VpfpoRegistrationEntity;

class VpfpoAcknowledgementXmlServiceTest {

    private static final String NAMESPACE = "http://www.dca.gov.uk/xmlschemas/libra";
    private final VpfpoAcknowledgementXmlService service = new VpfpoAcknowledgementXmlService();

    @Test
    void write_writesNamespacedAcknowledgements() throws Exception {
        VpfpoRegistrationEntity second = registration();
        second.setLjaCode((short) 7);
        second.setCtoCode(3);
        second.setTickerNumber("AB&<é>");
        second.setDefendantAccountId(456L);
        VpfpoRegistrationEntity first = registration();
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        service.write(List.of(first, second), output);

        assertThat(output.toString(StandardCharsets.UTF_8)).contains("encoding=\"UTF-8\"");
        Element root = root(output);
        assertThat(root.getLocalName()).isEqualTo("AcknowledgementMessage");
        assertThat(root.getNamespaceURI()).isEqualTo(NAMESPACE);
        assertThat(root.getAttribute("flow")).isEqualTo("AcknowledgementsFromTheCourt");
        assertThat(root.hasAttribute("Flow")).isFalse();
        assertThat(root.getAttribute("Interface")).isEqualTo("LibraFixedPenaltyOffice");
        assertThat(root.getAttribute("SchemaVersion")).isEqualTo("0.3c");

        NodeList acknowledgements = root.getElementsByTagNameNS(NAMESPACE, "Acknowledgement");
        assertThat(acknowledgements.getLength()).isEqualTo(2);
        assertFields((Element) acknowledgements.item(0), "1165", "35", "F10100145", "123");
        assertFields((Element) acknowledgements.item(1), "0007", "03", "AB&<é>", "456");
    }

    @ParameterizedTest
    @CsvSource({"0, 0, 0000, 00", "9999, 99, 9999, 99"})
    void write_formatsCodeBoundaries(short psa, int cto, String expectedPsa, String expectedCto) throws Exception {
        VpfpoRegistrationEntity registration = registration();
        registration.setLjaCode(psa);
        registration.setCtoCode(cto);
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        service.write(List.of(registration), output);

        Element acknowledgement = (Element) root(output).getElementsByTagNameNS(NAMESPACE, "Acknowledgement").item(0);
        assertFields(acknowledgement, expectedPsa, expectedCto, "F10100145", "123");
    }

    @Test
    void write_acceptsEmptyBatch() throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();

        service.write(List.of(), output);

        assertThat(root(output).getElementsByTagNameNS(NAMESPACE, "Acknowledgement").getLength()).isZero();
    }

    @Test
    void write_preservesStreamFailure() {
        IOException failure = new IOException("Stream unavailable");
        OutputStream output = new OutputStream() {
            @Override
            public void write(int value) throws IOException {
                throw failure;
            }
        };

        assertThatThrownBy(() -> service.write(List.of(registration()), output))
            .isInstanceOf(IllegalStateException.class)
            .hasMessage("Could not write VPFPO acknowledgement XML")
            .hasCauseInstanceOf(XMLStreamException.class)
            .hasRootCause(failure);
    }

    private static VpfpoRegistrationEntity registration() {
        return VpfpoRegistrationEntity.builder()
            .vpfpoRegistrationId(42L)
            .ljaCode((short) 1165)
            .ctoCode(35)
            .tickerNumber("F10100145")
            .defendantAccountId(123L)
            .build();
    }

    private static Element root(ByteArrayOutputStream output) throws Exception {
        return DocumentBuilderFactory.newDefaultNSInstance().newDocumentBuilder()
            .parse(new ByteArrayInputStream(output.toByteArray())).getDocumentElement();
    }

    private static void assertFields(Element acknowledgement, String... expectedValues) {
        NodeList fields = acknowledgement.getElementsByTagNameNS(NAMESPACE, "*");
        assertThat(IntStream.range(0, fields.getLength()).mapToObj(i -> fields.item(i).getLocalName()).toList())
            .containsExactly("PSACode", "CTOCode", "TicketNumber", "FineAccountNumber");
        assertThat(IntStream.range(0, fields.getLength()).mapToObj(i -> fields.item(i).getTextContent()).toList())
            .containsExactly(expectedValues);
    }
}
