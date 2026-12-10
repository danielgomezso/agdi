package com.agdi;

import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.SequenceGenerator;

@MappedSuperclass
@SequenceGenerator(name = "agdi_ids", sequenceName = "agdi_ids", allocationSize = 1)
abstract class GeneratedEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "agdi_ids")
    Long id;

    Long getId() {
        return id;
    }
}
