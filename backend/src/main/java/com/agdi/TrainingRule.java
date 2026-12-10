package com.agdi;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "training_rules")
class TrainingRule extends GeneratedEntity {
    String code;

    String title;

    String instructions;

    short displayOrder;

    Integer setRestSeconds;

    Integer exerciseRestSeconds;
}
