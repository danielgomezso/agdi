CREATE SEQUENCE agdi_ids START WITH 1000 INCREMENT BY 1;

CREATE TABLE roles (
    id BIGINT PRIMARY KEY,
    code VARCHAR(24) NOT NULL UNIQUE
);

CREATE TABLE branches (
    id BIGINT PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    address VARCHAR(240) NOT NULL,
    phone VARCHAR(30) NOT NULL,
    time_zone VARCHAR(64) NOT NULL,
    maps_url VARCHAR(500),
    exceptionally_closed BOOLEAN DEFAULT FALSE NOT NULL,
    slot_capacity INTEGER DEFAULT 12 NOT NULL CHECK (slot_capacity > 0)
);

CREATE TABLE users (
    id BIGINT PRIMARY KEY,
    role_id BIGINT NOT NULL,
    branch_id BIGINT,
    first_name VARCHAR(80) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    email VARCHAR(254) NOT NULL UNIQUE,
    auth_subject UUID DEFAULT RANDOM_UUID() NOT NULL UNIQUE,
    password_hash VARCHAR(100),
    is_enabled SMALLINT DEFAULT 1 NOT NULL CHECK (is_enabled IN (0, 1)),
    FOREIGN KEY (role_id) REFERENCES roles (id),
    FOREIGN KEY (branch_id) REFERENCES branches (id)
);

CREATE TABLE staff_branches (
    user_id BIGINT NOT NULL REFERENCES users (id),
    branch_id BIGINT NOT NULL REFERENCES branches (id),
    PRIMARY KEY (user_id, branch_id)
);

CREATE TABLE branch_schedules (
    id BIGINT PRIMARY KEY,
    branch_id BIGINT NOT NULL,
    iso_day_of_week SMALLINT NOT NULL CHECK (iso_day_of_week BETWEEN 1 AND 7),
    opens_at TIME NOT NULL,
    closes_at TIME NOT NULL,
    FOREIGN KEY (branch_id) REFERENCES branches (id),
    UNIQUE (branch_id, iso_day_of_week, opens_at),
    CHECK (closes_at > opens_at)
);

CREATE TABLE membership_packages (
    id BIGINT PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(500) NOT NULL,
    duration_days INTEGER NOT NULL CHECK (duration_days > 0),
    price DECIMAL(12, 2) NOT NULL CHECK (price >= 0),
    currency_code CHAR(3) NOT NULL,
    includes_nutrition SMALLINT DEFAULT 0 NOT NULL CHECK (includes_nutrition IN (0, 1)),
    is_available SMALLINT DEFAULT 1 NOT NULL CHECK (is_available IN (0, 1))
);

CREATE TABLE client_profiles (
    user_id BIGINT PRIMARY KEY,
    birth_date DATE NOT NULL,
    joined_on DATE NOT NULL,
    membership_status VARCHAR(20) NOT NULL CHECK (membership_status IN ('ACTIVE', 'OVERDUE', 'SUSPENDED', 'INACTIVE')),
    package_id BIGINT NOT NULL REFERENCES membership_packages (id),
    overdue_override VARCHAR(20) DEFAULT 'AUTOMATIC' NOT NULL CHECK (overdue_override IN ('AUTOMATIC', 'WAIVED', 'ENFORCED')),
    nutrition_enabled BOOLEAN,
    FOREIGN KEY (user_id) REFERENCES users (id),
    CHECK (joined_on > birth_date)
);

CREATE TABLE anthropometric_history (
    id BIGINT PRIMARY KEY,
    client_id BIGINT NOT NULL,
    recorded_by_id BIGINT NOT NULL,
    measured_on DATE NOT NULL,
    weight_kg DECIMAL(6, 2) NOT NULL CHECK (weight_kg > 0),
    height_cm DECIMAL(5, 2) NOT NULL CHECK (height_cm > 0),
    body_fat_percent DECIMAL(5, 2) CHECK (body_fat_percent BETWEEN 0 AND 100),
    muscle_mass_kg DECIMAL(6, 2) CHECK (muscle_mass_kg > 0 AND muscle_mass_kg <= weight_kg),
    muscle_percent DECIMAL(5, 2) CHECK (muscle_percent BETWEEN 0 AND 100),
    waist_cm DECIMAL(5, 2) CHECK (waist_cm > 0),
    FOREIGN KEY (client_id) REFERENCES client_profiles (user_id),
    FOREIGN KEY (recorded_by_id) REFERENCES users (id)
);

CREATE TABLE subscriptions_payments (
    id BIGINT PRIMARY KEY,
    client_id BIGINT NOT NULL,
    package_id BIGINT NOT NULL,
    starts_on DATE NOT NULL,
    ends_on DATE NOT NULL,
    due_on DATE NOT NULL,
    amount_due DECIMAL(12, 2) NOT NULL CHECK (amount_due >= 0),
    currency_code CHAR(3) NOT NULL,
    payment_status VARCHAR(20) NOT NULL CHECK (payment_status IN ('PENDING', 'PAID', 'OVERDUE', 'CANCELLED')),
    paid_on DATE,
    payment_method VARCHAR(24) CHECK (payment_method IN ('CASH', 'CARD', 'BANK_TRANSFER', 'SINPE_MOBILE')),
    FOREIGN KEY (client_id) REFERENCES client_profiles (user_id),
    FOREIGN KEY (package_id) REFERENCES membership_packages (id),
    UNIQUE (client_id, starts_on),
    CHECK (ends_on >= starts_on),
    CHECK (due_on <= ends_on),
    CHECK ((payment_status = 'PAID' AND paid_on IS NOT NULL AND payment_method IS NOT NULL) OR
           (payment_status <> 'PAID' AND paid_on IS NULL AND payment_method IS NULL))
);

CREATE TABLE change_requests (
    id BIGINT PRIMARY KEY,
    client_id BIGINT NOT NULL,
    request_type VARCHAR(24) NOT NULL CHECK (request_type IN ('BRANCH', 'MEMBERSHIP')),
    target_branch_id BIGINT REFERENCES branches (id),
    target_package_id BIGINT REFERENCES membership_packages (id),
    details VARCHAR(1000) NOT NULL,
    requested_on DATE NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED')),
    reviewed_by_id BIGINT,
    reviewed_on DATE,
    review_notes VARCHAR(1000),
    FOREIGN KEY (client_id) REFERENCES client_profiles (user_id),
    FOREIGN KEY (reviewed_by_id) REFERENCES users (id),
    CHECK ((request_type = 'BRANCH' AND target_branch_id IS NOT NULL AND target_package_id IS NULL) OR
           (request_type = 'MEMBERSHIP' AND target_package_id IS NOT NULL AND target_branch_id IS NULL)),
    CHECK ((status = 'PENDING' AND reviewed_by_id IS NULL AND reviewed_on IS NULL) OR
           (status IN ('APPROVED', 'REJECTED') AND reviewed_by_id IS NOT NULL
            AND reviewed_on IS NOT NULL AND reviewed_on >= requested_on))
);

CREATE TABLE exercise_catalog (
    id BIGINT PRIMARY KEY,
    name VARCHAR(120) NOT NULL UNIQUE,
    muscle_group VARCHAR(80) NOT NULL,
    equipment VARCHAR(200) NOT NULL,
    instructions VARCHAR(2000) NOT NULL
);

CREATE TABLE routines (
    id BIGINT PRIMARY KEY,
    client_id BIGINT NOT NULL,
    trainer_id BIGINT NOT NULL,
    name VARCHAR(120) NOT NULL,
    goal VARCHAR(500) NOT NULL,
    starts_on DATE NOT NULL,
    ends_on DATE,
    FOREIGN KEY (client_id) REFERENCES client_profiles (user_id),
    FOREIGN KEY (trainer_id) REFERENCES users (id),
    CHECK (ends_on >= starts_on)
);

CREATE TABLE routine_exercises (
    id BIGINT PRIMARY KEY,
    routine_id BIGINT NOT NULL,
    exercise_id BIGINT NOT NULL,
    iso_day_of_week SMALLINT NOT NULL CHECK (iso_day_of_week BETWEEN 1 AND 7),
    exercise_order SMALLINT NOT NULL CHECK (exercise_order > 0),
    set_count SMALLINT NOT NULL CHECK (set_count > 0),
    repetition_count SMALLINT CHECK (repetition_count > 0),
    duration_seconds INTEGER CHECK (duration_seconds > 0),
    rest_seconds INTEGER NOT NULL CHECK (rest_seconds >= 0),
    FOREIGN KEY (routine_id) REFERENCES routines (id),
    FOREIGN KEY (exercise_id) REFERENCES exercise_catalog (id),
    UNIQUE (routine_id, iso_day_of_week, exercise_order),
    CHECK (repetition_count IS NOT NULL OR duration_seconds IS NOT NULL)
);

CREATE TABLE personal_routine_days (
    client_id BIGINT NOT NULL,
    iso_day_of_week SMALLINT NOT NULL CHECK (iso_day_of_week BETWEEN 1 AND 7),
    exercises VARCHAR(2000) NOT NULL,
    PRIMARY KEY (client_id, iso_day_of_week),
    FOREIGN KEY (client_id) REFERENCES client_profiles (user_id)
);

CREATE TABLE training_rules (
    id BIGINT PRIMARY KEY,
    code VARCHAR(50) NOT NULL UNIQUE,
    title VARCHAR(120) NOT NULL,
    instructions VARCHAR(1000) NOT NULL,
    display_order SMALLINT NOT NULL UNIQUE CHECK (display_order > 0),
    set_rest_seconds INTEGER CHECK (set_rest_seconds >= 0),
    exercise_rest_seconds INTEGER CHECK (exercise_rest_seconds >= 0)
);

CREATE TABLE nutrition_plans (
    id BIGINT PRIMARY KEY,
    client_id BIGINT NOT NULL,
    nutritionist_id BIGINT NOT NULL,
    title VARCHAR(120) NOT NULL,
    guidance VARCHAR(2000) NOT NULL,
    meal_schedule VARCHAR(2000),
    allowed_foods VARCHAR(1000),
    restricted_foods VARCHAR(1000),
    starts_on DATE NOT NULL,
    ends_on DATE,
    status VARCHAR(20) NOT NULL CHECK (status IN ('DRAFT', 'ACTIVE', 'ARCHIVED')),
    FOREIGN KEY (client_id) REFERENCES client_profiles (user_id),
    FOREIGN KEY (nutritionist_id) REFERENCES users (id),
    CHECK (ends_on >= starts_on)
);

CREATE TABLE slot_reservations (
    id BIGINT PRIMARY KEY,
    client_id BIGINT NOT NULL,
    branch_id BIGINT NOT NULL,
    reserved_for DATE NOT NULL,
    starts_at TIME NOT NULL,
    ends_at TIME NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('BOOKED', 'CANCELLED', 'ATTENDED', 'NO_SHOW')),
    FOREIGN KEY (client_id) REFERENCES client_profiles (user_id),
    FOREIGN KEY (branch_id) REFERENCES branches (id),
    UNIQUE (client_id, branch_id, reserved_for, starts_at),
    CHECK (ends_at > starts_at)
);

CREATE TABLE staff_attendance (
    id BIGINT PRIMARY KEY,
    staff_id BIGINT NOT NULL,
    branch_id BIGINT NOT NULL,
    worked_on DATE NOT NULL,
    checked_in_at TIMESTAMP WITH TIME ZONE NOT NULL,
    checked_out_at TIMESTAMP WITH TIME ZONE,
    FOREIGN KEY (staff_id) REFERENCES users (id),
    FOREIGN KEY (branch_id) REFERENCES branches (id),
    UNIQUE (staff_id, worked_on, checked_in_at),
    CHECK (checked_out_at > checked_in_at)
);

CREATE TABLE landing_config (
    config_key VARCHAR(60) PRIMARY KEY,
    config_value VARCHAR(2000) NOT NULL
);

CREATE TABLE feature_flags (
    flag_key VARCHAR(60) PRIMARY KEY,
    enabled BOOLEAN NOT NULL
);

CREATE INDEX slot_reservations_branch_date ON slot_reservations (branch_id, reserved_for, starts_at);
CREATE INDEX staff_attendance_worked_on ON staff_attendance (worked_on, staff_id);
CREATE INDEX routines_client ON routines (client_id);
CREATE INDEX nutrition_plans_client ON nutrition_plans (client_id);
CREATE INDEX anthropometric_history_client ON anthropometric_history (client_id, measured_on);
