# Diagrama Entidad-Relación de AGDI

El esquema completo, las restricciones, los índices y las claves están en [`01_schema.sql`](01_schema.sql). El diagrama completo presenta las 20 tablas, 132 columnas y 26 claves foráneas. Las dos referencias de destino de una solicitud representan tipos alternativos de cambio.

[Ver el ERD en SVG](erd-diagram.svg) · [Descargar el PNG en alta resolución](erd-diagram.png)

![Diagrama entidad–relación de AGDI](erd-diagram.svg)

## Vista rápida de las relaciones

```mermaid
erDiagram
    roles ||--o{ users : asigna
    branches o|--o{ users : sede_del_cliente
    users ||--o{ staff_branches : asigna
    branches ||--o{ staff_branches : recibe
    branches ||--o{ branch_schedules : programa
    users ||--o| client_profiles : perfila
    membership_packages ||--o{ client_profiles : plan_actual
    client_profiles ||--o{ subscriptions_payments : paga
    membership_packages ||--o{ subscriptions_payments : cotiza
    client_profiles ||--o{ change_requests : solicita
    users o|--o{ change_requests : revisa
    branches o|--o{ change_requests : sede_destino
    membership_packages o|--o{ change_requests : paquete_destino
    client_profiles ||--o{ anthropometric_history : mide
    users ||--o{ anthropometric_history : registra
    client_profiles ||--o{ routines : recibe
    users ||--o{ routines : prepara
    routines ||--o{ routine_exercises : ordena
    exercise_catalog ||--o{ routine_exercises : detalla
    client_profiles ||--o{ personal_routine_days : organiza
    client_profiles ||--o{ nutrition_plans : recibe
    users ||--o{ nutrition_plans : prescribe
    client_profiles ||--o{ slot_reservations : reserva
    branches ||--o{ slot_reservations : recibe
    users ||--o{ staff_attendance : marca
    branches ||--o{ staff_attendance : registra
    training_rules {
        bigint id PK
        varchar code UK
    }
    landing_config {
        varchar config_key PK
    }
    feature_flags {
        varchar flag_key PK
    }
```
