package uk.gov.hmcts.opal.filehandler.service;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import javax.xml.stream.XMLOutputFactory;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamWriter;
import org.springframework.stereotype.Service;
import uk.gov.hmcts.opal.filehandler.entity.VpfpoRegistrationEntity;

@Service
public class VpfpoAcknowledgementXmlService {

    private static final String NAMESPACE = "http://www.dca.gov.uk/xmlschemas/libra";

    public void write(List<VpfpoRegistrationEntity> registrations, OutputStream output) {
        try {
            XMLStreamWriter writer = XMLOutputFactory.newFactory()
                .createXMLStreamWriter(output, StandardCharsets.UTF_8.name());

            writer.writeStartDocument(StandardCharsets.UTF_8.name(), "1.0");
            writer.setDefaultNamespace(NAMESPACE);
            writer.writeStartElement("", "AcknowledgementMessage", NAMESPACE);
            writer.writeDefaultNamespace(NAMESPACE);
            writer.writeAttribute("Flow", "AcknowledgementsFromTheCourt");
            writer.writeAttribute("Interface", "LibraFixedPenaltyOffice");
            writer.writeAttribute("SchemaVersion", "0.3c");

            for (VpfpoRegistrationEntity registration : registrations) {
                writer.writeStartElement("", "Acknowledgement", NAMESPACE);
                writeElement(writer, "PSACode", String.format(Locale.ROOT, "%04d", registration.getLjaCode()));
                writeElement(writer, "CTOCode", String.format(Locale.ROOT, "%02d", registration.getCtoCode()));
                writeElement(writer, "TicketNumber", registration.getTickerNumber());
                writeElement(writer, "FineAccountNumber", registration.getDefendantAccountId().toString());
                writer.writeEndElement();
            }

            writer.writeEndElement();
            writer.writeEndDocument();
            writer.flush();
            writer.close();
        } catch (XMLStreamException exception) {
            throw new IllegalStateException("Could not write VPFPO acknowledgement XML", exception);
        }
    }

    private void writeElement(XMLStreamWriter writer, String name, String value) throws XMLStreamException {
        writer.writeStartElement("", name, NAMESPACE);
        writer.writeCharacters(value);
        writer.writeEndElement();
    }
}
