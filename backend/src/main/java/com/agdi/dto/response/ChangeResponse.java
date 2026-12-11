package com.agdi.dto.response;

import java.time.LocalDate;
import com.agdi.model.enums.RequestType;
import com.agdi.model.enums.ReviewStatus;

public final class ChangeResponse {
    private ChangeResponse() {
    }

    public record Request(Long id, Long clientId, RequestType type, Long targetId, String details, LocalDate requestedOn,
                   ReviewStatus status, Long reviewedById, LocalDate reviewedOn, String reviewNotes) {}
}
