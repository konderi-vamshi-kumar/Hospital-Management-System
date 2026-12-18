CREATE TABLE IF NOT EXISTS users (
    id BIGSERIAL PRIMARY KEY,
    username TEXT NOT NULL,
    password_hash TEXT NOT NULL,
    created_at TEXT NOT NULL DEFAULT
        to_char(CURRENT_TIMESTAMP AT TIME ZONE 'UTC', 'YYYY-MM-DD"T"HH24:MI:SS.MS"Z"')
);

CREATE UNIQUE INDEX IF NOT EXISTS idx_users_username_lower
    ON users (lower(username));

CREATE TABLE IF NOT EXISTS user_roles (
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role TEXT NOT NULL CHECK (role IN ('PATIENT', 'SUPER_ADMIN')),
    created_at TEXT NOT NULL DEFAULT
        to_char(CURRENT_TIMESTAMP AT TIME ZONE 'UTC', 'YYYY-MM-DD"T"HH24:MI:SS.MS"Z"'),
    PRIMARY KEY (user_id, role)
);

INSERT INTO user_roles (user_id, role)
SELECT users.id, 'PATIENT'
FROM users
WHERE NOT EXISTS (
    SELECT 1 FROM user_roles WHERE user_roles.user_id = users.id AND role = 'PATIENT'
);

CREATE TABLE IF NOT EXISTS hospitals (
    id BIGSERIAL PRIMARY KEY,
    name TEXT NOT NULL,
    status TEXT NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TEXT NOT NULL DEFAULT
        to_char(CURRENT_TIMESTAMP AT TIME ZONE 'UTC', 'YYYY-MM-DD"T"HH24:MI:SS.MS"Z"')
);

CREATE TABLE IF NOT EXISTS hospital_memberships (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    hospital_id BIGINT NOT NULL REFERENCES hospitals(id) ON DELETE CASCADE,
    role TEXT NOT NULL CHECK (role IN ('HOSPITAL_ADMIN', 'DOCTOR')),
    status TEXT NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INVITED', 'DISABLED')),
    created_at TEXT NOT NULL DEFAULT
        to_char(CURRENT_TIMESTAMP AT TIME ZONE 'UTC', 'YYYY-MM-DD"T"HH24:MI:SS.MS"Z"'),
    UNIQUE (user_id, hospital_id, role)
);

CREATE INDEX IF NOT EXISTS idx_hospital_memberships_user
    ON hospital_memberships (user_id, status);
CREATE INDEX IF NOT EXISTS idx_hospital_memberships_hospital
    ON hospital_memberships (hospital_id, status);

CREATE UNIQUE INDEX IF NOT EXISTS idx_doctor_membership_single_hospital
    ON hospital_memberships (user_id)
    WHERE role = 'DOCTOR';

CREATE TABLE IF NOT EXISTS branches (
    id BIGSERIAL PRIMARY KEY,
    hospital_id BIGINT NOT NULL REFERENCES hospitals(id) ON DELETE CASCADE,
    name TEXT NOT NULL,
    address TEXT NOT NULL,
    phone TEXT,
    status TEXT NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TEXT NOT NULL DEFAULT
        to_char(CURRENT_TIMESTAMP AT TIME ZONE 'UTC', 'YYYY-MM-DD"T"HH24:MI:SS.MS"Z"'),
    UNIQUE (hospital_id, name)
);

CREATE UNIQUE INDEX IF NOT EXISTS idx_branches_hospital_name_lower
    ON branches (hospital_id, lower(name));
CREATE INDEX IF NOT EXISTS idx_branches_hospital
    ON branches (hospital_id, status);

CREATE TABLE IF NOT EXISTS departments (
    id BIGSERIAL PRIMARY KEY,
    hospital_id BIGINT NOT NULL REFERENCES hospitals(id) ON DELETE CASCADE,
    name TEXT NOT NULL,
    description TEXT,
    status TEXT NOT NULL DEFAULT 'ACTIVE' CHECK (status IN ('ACTIVE', 'INACTIVE')),
    created_at TEXT NOT NULL DEFAULT
        to_char(CURRENT_TIMESTAMP AT TIME ZONE 'UTC', 'YYYY-MM-DD"T"HH24:MI:SS.MS"Z"'),
    UNIQUE (hospital_id, name)
);

CREATE UNIQUE INDEX IF NOT EXISTS idx_departments_hospital_name_lower
    ON departments (hospital_id, lower(name));
CREATE INDEX IF NOT EXISTS idx_departments_hospital
    ON departments (hospital_id, status);

CREATE TABLE IF NOT EXISTS staff_invitations (
    id BIGSERIAL PRIMARY KEY,
    hospital_id BIGINT NOT NULL REFERENCES hospitals(id) ON DELETE CASCADE,
    role TEXT NOT NULL CHECK (role IN ('HOSPITAL_ADMIN', 'DOCTOR')),
    token_hash TEXT NOT NULL UNIQUE CHECK (length(token_hash) = 64),
    status TEXT NOT NULL DEFAULT 'PENDING'
        CHECK (status IN ('PENDING', 'ACCEPTED', 'REVOKED')),
    invited_by_user_id BIGINT NOT NULL REFERENCES users(id),
    accepted_by_user_id BIGINT REFERENCES users(id) ON DELETE SET NULL,
    created_at TEXT NOT NULL DEFAULT
        to_char(CURRENT_TIMESTAMP AT TIME ZONE 'UTC', 'YYYY-MM-DD"T"HH24:MI:SS.MS"Z"'),
    expires_at TEXT NOT NULL,
    accepted_at TEXT
);

CREATE INDEX IF NOT EXISTS idx_staff_invitations_hospital
    ON staff_invitations (hospital_id, status, expires_at);

CREATE TABLE IF NOT EXISTS doctor_profiles (
    id BIGSERIAL PRIMARY KEY,
    membership_id BIGINT NOT NULL UNIQUE
        REFERENCES hospital_memberships(id) ON DELETE CASCADE,
    full_name TEXT NOT NULL,
    phone TEXT,
    qualifications TEXT NOT NULL,
    medical_registration_number TEXT NOT NULL,
    bio TEXT,
    created_at TEXT NOT NULL DEFAULT
        to_char(CURRENT_TIMESTAMP AT TIME ZONE 'UTC', 'YYYY-MM-DD"T"HH24:MI:SS.MS"Z"'),
    updated_at TEXT NOT NULL DEFAULT
        to_char(CURRENT_TIMESTAMP AT TIME ZONE 'UTC', 'YYYY-MM-DD"T"HH24:MI:SS.MS"Z"')
);

CREATE TABLE IF NOT EXISTS doctor_branch_assignments (
    doctor_profile_id BIGINT NOT NULL REFERENCES doctor_profiles(id) ON DELETE CASCADE,
    branch_id BIGINT NOT NULL REFERENCES branches(id) ON DELETE CASCADE,
    created_at TEXT NOT NULL DEFAULT
        to_char(CURRENT_TIMESTAMP AT TIME ZONE 'UTC', 'YYYY-MM-DD"T"HH24:MI:SS.MS"Z"'),
    PRIMARY KEY (doctor_profile_id, branch_id)
);

CREATE TABLE IF NOT EXISTS doctor_department_assignments (
    doctor_profile_id BIGINT NOT NULL REFERENCES doctor_profiles(id) ON DELETE CASCADE,
    department_id BIGINT NOT NULL REFERENCES departments(id) ON DELETE CASCADE,
    created_at TEXT NOT NULL DEFAULT
        to_char(CURRENT_TIMESTAMP AT TIME ZONE 'UTC', 'YYYY-MM-DD"T"HH24:MI:SS.MS"Z"'),
    PRIMARY KEY (doctor_profile_id, department_id)
);

CREATE INDEX IF NOT EXISTS idx_doctor_branch_assignments_branch
    ON doctor_branch_assignments (branch_id);
CREATE INDEX IF NOT EXISTS idx_doctor_department_assignments_department
    ON doctor_department_assignments (department_id);

CREATE TABLE IF NOT EXISTS demo_discharge_records (
    ipid TEXT PRIMARY KEY,
    patient_name TEXT NOT NULL,
    admission_date TEXT NOT NULL,
    discharge_date TEXT NOT NULL,
    diagnosis TEXT NOT NULL,
    discharge_summary TEXT NOT NULL,
    medications TEXT NOT NULL,
    follow_up_instructions TEXT NOT NULL,
    custom_fields TEXT NOT NULL DEFAULT '{}',
    updated_at TEXT NOT NULL DEFAULT
        to_char(CURRENT_TIMESTAMP AT TIME ZONE 'UTC', 'YYYY-MM-DD"T"HH24:MI:SS.MS"Z"'),
    CHECK (length(ipid) BETWEEN 1 AND 40),
    CHECK (length(patient_name) BETWEEN 1 AND 120),
    CHECK (discharge_date >= admission_date)
);

CREATE UNIQUE INDEX IF NOT EXISTS idx_demo_discharge_ipid_lower
    ON demo_discharge_records (lower(ipid));

INSERT INTO demo_discharge_records (
    ipid, patient_name, admission_date, discharge_date, diagnosis,
    discharge_summary, medications, follow_up_instructions
) VALUES (
    'DEMO-IPID-001',
    'Demo Patient One',
    '2025-11-12',
    '2025-11-14',
    'Demo diagnosis: mild dehydration',
    'Synthetic demonstration record. The patient improved with oral fluids and was discharged in stable condition.',
    'Demo only: oral rehydration solution as directed.',
    'Demo only: schedule a fictional follow-up in one week.'
) ON CONFLICT DO NOTHING;

INSERT INTO demo_discharge_records (
    ipid, patient_name, admission_date, discharge_date, diagnosis,
    discharge_summary, medications, follow_up_instructions
) VALUES (
    'DEMO-IPID-002',
    'Demo Patient Two',
    '2025-12-03',
    '2025-12-05',
    'Demo diagnosis: uncomplicated viral illness',
    'Synthetic demonstration record. Symptoms improved with supportive care; discharged in stable condition.',
    'Demo only: supportive care; no real prescription.',
    'Demo only: fictional follow-up if symptoms persist.'
) ON CONFLICT DO NOTHING;
