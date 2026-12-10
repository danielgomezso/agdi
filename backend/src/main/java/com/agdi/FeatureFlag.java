package com.agdi;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "feature_flags")
class FeatureFlag {
    @Id
    String flagKey;

    boolean enabled;
}
