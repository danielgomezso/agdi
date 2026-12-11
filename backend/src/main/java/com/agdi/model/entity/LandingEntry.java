package com.agdi.model.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "landing_config")
public class LandingEntry {
    @Id
    public String configKey;

    public String configValue;
}
