package com.agdi.model.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "branches")
public class Branch extends GeneratedEntity {
    public String name;

    public String address;

    public String phone;

    public String timeZone;

    public String mapsUrl;

    public boolean exceptionallyClosed;

    public int slotCapacity;
}
