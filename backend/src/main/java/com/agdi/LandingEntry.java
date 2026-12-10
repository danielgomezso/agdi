package com.agdi;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "landing_config")
class LandingEntry {
    @Id
    String configKey;

    String configValue;
}
