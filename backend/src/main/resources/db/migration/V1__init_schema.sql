CREATE TABLE pod (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(120) NOT NULL UNIQUE,
    lead_employee_id BIGINT
);

CREATE TABLE employee (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    email VARCHAR(180) NOT NULL UNIQUE,
    pod_id BIGINT REFERENCES pod(id) ON DELETE SET NULL,
    role VARCHAR(100) NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE
);

ALTER TABLE pod
    ADD CONSTRAINT fk_pod_lead_employee
    FOREIGN KEY (lead_employee_id) REFERENCES employee(id) ON DELETE SET NULL;

CREATE TABLE brand (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(150) NOT NULL UNIQUE,
    calendar_type VARCHAR(40) NOT NULL CHECK (calendar_type IN ('ALL_365', 'DAILY_EXCEPT_HOLIDAYS', 'SUNDAYS_AND_HOLIDAYS_OFF')),
    notes TEXT
);

CREATE TABLE process (
    id BIGSERIAL PRIMARY KEY,
    brand_id BIGINT NOT NULL REFERENCES brand(id) ON DELETE CASCADE,
    name VARCHAR(80) NOT NULL,
    calendar_type VARCHAR(40) CHECK (calendar_type IN ('ALL_365', 'DAILY_EXCEPT_HOLIDAYS', 'SUNDAYS_AND_HOLIDAYS_OFF')),
    default_min_staff INT NOT NULL DEFAULT 1 CHECK (default_min_staff >= 0),
    UNIQUE (brand_id, name)
);

CREATE TABLE process_day_rule (
    id BIGSERIAL PRIMARY KEY,
    process_id BIGINT NOT NULL REFERENCES process(id) ON DELETE CASCADE,
    weekday VARCHAR(20),
    specific_date DATE,
    min_staff INT NOT NULL CHECK (min_staff >= 0),
    CHECK (weekday IS NOT NULL OR specific_date IS NOT NULL)
);

CREATE TABLE assignment (
    id BIGSERIAL PRIMARY KEY,
    employee_id BIGINT NOT NULL REFERENCES employee(id) ON DELETE CASCADE,
    process_id BIGINT NOT NULL REFERENCES process(id) ON DELETE CASCADE,
    is_backup BOOLEAN NOT NULL DEFAULT FALSE,
    UNIQUE (employee_id, process_id)
);

CREATE TABLE public_holiday (
    id BIGSERIAL PRIMARY KEY,
    date DATE NOT NULL,
    name VARCHAR(150) NOT NULL,
    applies_to_all BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE holiday_brand (
    holiday_id BIGINT NOT NULL REFERENCES public_holiday(id) ON DELETE CASCADE,
    brand_id BIGINT NOT NULL REFERENCES brand(id) ON DELETE CASCADE,
    PRIMARY KEY (holiday_id, brand_id)
);

CREATE TABLE weekly_off_rule (
    id BIGSERIAL PRIMARY KEY,
    employee_id BIGINT NOT NULL UNIQUE REFERENCES employee(id) ON DELETE CASCADE,
    offs_per_week INT NOT NULL DEFAULT 1 CHECK (offs_per_week >= 0 AND offs_per_week <= 7),
    preferred_days TEXT[] NOT NULL DEFAULT '{}',
    is_mandatory BOOLEAN NOT NULL DEFAULT TRUE
);

CREATE TABLE time_off (
    id BIGSERIAL PRIMARY KEY,
    employee_id BIGINT NOT NULL REFERENCES employee(id) ON DELETE CASCADE,
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    type VARCHAR(20) NOT NULL CHECK (type IN ('LEAVE', 'COMP_OFF')),
    status VARCHAR(20) NOT NULL CHECK (status IN ('PENDING', 'APPROVED')),
    reason TEXT,
    CHECK (end_date >= start_date)
);

CREATE TABLE roster (
    id BIGSERIAL PRIMARY KEY,
    year INT NOT NULL,
    month INT NOT NULL CHECK (month >= 1 AND month <= 12),
    status VARCHAR(20) NOT NULL CHECK (status IN ('DRAFT', 'PUBLISHED')),
    generated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    override_reason TEXT,
    UNIQUE (year, month)
);

CREATE TABLE roster_entry (
    id BIGSERIAL PRIMARY KEY,
    roster_id BIGINT NOT NULL REFERENCES roster(id) ON DELETE CASCADE,
    employee_id BIGINT NOT NULL REFERENCES employee(id) ON DELETE CASCADE,
    date DATE NOT NULL,
    status VARCHAR(20) NOT NULL CHECK (status IN ('WORKING', 'WEEKLY_OFF', 'HOLIDAY', 'LEAVE', 'COMP_OFF')),
    source VARCHAR(20) NOT NULL CHECK (source IN ('GENERATED', 'MANUAL', 'LOCKED')),
    UNIQUE (roster_id, employee_id, date)
);

CREATE TABLE conflict (
    id BIGSERIAL PRIMARY KEY,
    roster_id BIGINT NOT NULL REFERENCES roster(id) ON DELETE CASCADE,
    severity VARCHAR(20) NOT NULL CHECK (severity IN ('MANDATORY', 'PREFERENCE')),
    type VARCHAR(60) NOT NULL,
    brand_id BIGINT REFERENCES brand(id) ON DELETE SET NULL,
    process_id BIGINT REFERENCES process(id) ON DELETE SET NULL,
    employee_id BIGINT REFERENCES employee(id) ON DELETE SET NULL,
    date DATE,
    message TEXT NOT NULL,
    suggested_fix_json JSONB NOT NULL DEFAULT '[]'::jsonb
);

CREATE TABLE change_log (
    id BIGSERIAL PRIMARY KEY,
    roster_id BIGINT NOT NULL REFERENCES roster(id) ON DELETE CASCADE,
    who VARCHAR(150) NOT NULL,
    what VARCHAR(200) NOT NULL,
    before_state TEXT,
    after_state TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_roster_entry_roster_date ON roster_entry(roster_id, date);
CREATE INDEX idx_conflict_roster_severity ON conflict(roster_id, severity);
CREATE INDEX idx_time_off_emp_dates ON time_off(employee_id, start_date, end_date);
