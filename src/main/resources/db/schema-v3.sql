ALTER TABLE students ADD COLUMN ethnicity VARCHAR(120) NOT NULL DEFAULT '';
ALTER TABLE students ADD COLUMN political_status VARCHAR(120) NOT NULL DEFAULT '';
ALTER TABLE students ADD COLUMN birth_date VARCHAR(120) NOT NULL DEFAULT '';
ALTER TABLE students ADD COLUMN enrollment_status VARCHAR(120) NOT NULL DEFAULT '';
CREATE TABLE classes (
    class_name VARCHAR(120) PRIMARY KEY,
    head_teacher VARCHAR(120) NOT NULL,
    counselor VARCHAR(120) NOT NULL,
    phone VARCHAR(120) NOT NULL
);
CREATE TABLE reward_punishments (
    record_id VARCHAR(120) PRIMARY KEY,
    student_id VARCHAR(120) NOT NULL REFERENCES students(student_id),
    record_type VARCHAR(120) NOT NULL,
    title VARCHAR(120) NOT NULL,
    record_level VARCHAR(120) NOT NULL,
    amount VARCHAR(120) NOT NULL,
    academic_year VARCHAR(120) NOT NULL,
    record_date VARCHAR(120) NOT NULL,
    note VARCHAR(2048) NOT NULL,
    CONSTRAINT reward_type_check CHECK (record_type IN ('Disciplinary action','Scholarship','Competition award'))
);
CREATE INDEX rewards_student_index ON reward_punishments(student_id);
UPDATE sims_schema SET version=3;
