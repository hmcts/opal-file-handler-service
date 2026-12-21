package uk.gov.hmcts.opal.filehandler.service.pdpl.request;

import java.util.List;
import lombok.Builder;
import lombok.NonNull;

@Builder
public record LogAllPayOutPdplRequest(@NonNull Long interfaceFileId,
                                      @NonNull Long creatorId,
                                      @NonNull List<AllPayDebtor> debtors) {

    // TODO this could be binned and just pass in the full Card payments DTO
    @Builder
    public record AllPayDebtor(@NonNull String type, @NonNull String name) { }
}
