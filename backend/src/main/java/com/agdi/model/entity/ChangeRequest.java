package com.agdi.model.entity;

import com.agdi.model.enums.RequestType;
import com.agdi.model.enums.ReviewStatus;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "change_requests")
public class ChangeRequest extends GeneratedEntity {
    public Long clientId;

    @Enumerated(EnumType.STRING)
    public RequestType requestType;

    public Long targetBranchId;

    public Long targetPackageId;

    public String details;

    public LocalDate requestedOn;

    @Enumerated(EnumType.STRING)
    public ReviewStatus status;

    public Long reviewedById;

    public LocalDate reviewedOn;

    public String reviewNotes;
}
