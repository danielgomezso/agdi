package com.agdi;

import java.time.LocalDate;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

final class ChangeDtos {
    private ChangeDtos() {
    }

    record Create(@NotNull RequestType type, @NotNull @Positive Long targetId, @NotBlank @Size(max = 1000) String details) {}

    record Review(@NotNull Boolean approved, @Size(max = 1000) String notes) {}

    record Request(Long id, Long clientId, RequestType type, Long targetId, String details, LocalDate requestedOn,
                   ReviewStatus status, Long reviewedById, LocalDate reviewedOn, String reviewNotes) {
        static Request of(ChangeRequest change) {
            Long target = change.requestType == RequestType.BRANCH ? change.targetBranchId : change.targetPackageId;
            return new Request(change.id, change.clientId, change.requestType, target, change.details, change.requestedOn,
                    change.status, change.reviewedById, change.reviewedOn, change.reviewNotes);
        }
    }
}
