package com.agdi;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "branches")
class Branch extends GeneratedEntity {
    String name;

    String address;

    String phone;

    String timeZone;

    String mapsUrl;

    boolean exceptionallyClosed;

    int slotCapacity;
}
