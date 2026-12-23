package uk.gov.hmcts.opal.filehandler.entity;

import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import uk.gov.hmcts.opal.logging.integration.dto.IdentifierType;

@AllArgsConstructor
@NoArgsConstructor
public enum PdplIdentifierType implements IdentifierType {
    OPAL_USER_ID,
    FILE_HANDLER_INTERFACE_FILE,
    DEFENDANT_PARTY_ID,
    PARENT_GUARDIAN_PARTY_ID("PARENT/GUARDIAN_PARTY_ID");

    private String friendlyName;

    @Override
    public String getType() {
        return friendlyName == null ? this.name() : friendlyName;
    }
}
