package uk.gov.hmcts.opal.filehandler.service.pdpl.request;

import java.util.List;
import lombok.Builder;
import lombok.Getter;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import uk.gov.hmcts.opal.filehandler.entity.PdplIdentifierType;

@RequiredArgsConstructor
@Builder
@Getter
public class LogAllPayOutPdplRequest {
    @NonNull
    private final Long interfaceFileId;
    @NonNull
    private final Long creatorId;
    @NonNull
    private final List<AllPayDebtor> debtors;

    @RequiredArgsConstructor
    @Builder
    @Getter
    public class AllPayDebtor {
        @NonNull
        private final PdplIdentifierType type; // TODO this is implementation bleed
        @NonNull
        private final String name;
    }
}
