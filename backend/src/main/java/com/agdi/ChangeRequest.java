package com.agdi;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "change_requests")
class ChangeRequest extends GeneratedEntity {
    Long clientId;

    @Enumerated(EnumType.STRING)
    RequestType requestType;

    Long targetBranchId;

    Long targetPackageId;

    String details;

    LocalDate requestedOn;

    @Enumerated(EnumType.STRING)
    ReviewStatus status;

    Long reviewedById;

    LocalDate reviewedOn;

    String reviewNotes;
}
