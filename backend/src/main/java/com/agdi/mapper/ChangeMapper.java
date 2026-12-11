package com.agdi.mapper;

import com.agdi.model.entity.ChangeRequest;
import com.agdi.dto.response.ChangeResponse;
import com.agdi.model.enums.RequestType;

public final class ChangeMapper {
    private ChangeMapper() {
    }

    public static ChangeResponse.Request toRequest(ChangeRequest change) {
        Long target = change.requestType == RequestType.BRANCH ? change.targetBranchId : change.targetPackageId;
        return new ChangeResponse.Request(change.id, change.clientId, change.requestType, target, change.details, change.requestedOn,
                change.status, change.reviewedById, change.reviewedOn, change.reviewNotes);
    }
}
