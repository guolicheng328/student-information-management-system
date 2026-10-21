CREATE TABLE sims_schema (version INTEGER NOT NULL PRIMARY KEY);
CREATE TABLE students (
 student_id VARCHAR(120) PRIMARY KEY CHECK (LENGTH(TRIM(student_id)) > 0),
 student_name VARCHAR(120) NOT NULL CHECK (LENGTH(TRIM(student_name)) > 0),
 gender VARCHAR(120) NOT NULL, major VARCHAR(120) NOT NULL,
 class_name VARCHAR(120) NOT NULL, college VARCHAR(120) NOT NULL,
 phone VARCHAR(120) NOT NULL, enroll_year VARCHAR(120) NOT NULL
);
CREATE TABLE courses (
 course_id VARCHAR(120) PRIMARY KEY CHECK (LENGTH(TRIM(course_id)) > 0),
 course_name VARCHAR(120) NOT NULL CHECK (LENGTH(TRIM(course_name)) > 0),
 teacher VARCHAR(120) NOT NULL, credit DOUBLE NOT NULL CHECK (credit > 0),
 category VARCHAR(16) NOT NULL CHECK (category IN ('COMPULSORY','ELECTIVE')),
 college VARCHAR(120) NOT NULL, schedule_text VARCHAR(240) NOT NULL, semester VARCHAR(120) NOT NULL
);
CREATE TABLE enrollments (
 student_id VARCHAR(120) NOT NULL REFERENCES students(student_id),
 course_id VARCHAR(120) NOT NULL REFERENCES courses(course_id),
 semester VARCHAR(120) NOT NULL CHECK (LENGTH(TRIM(semester)) > 0), completed BOOLEAN NOT NULL,
 PRIMARY KEY (student_id,course_id,semester)
);
CREATE TABLE grades (
 student_id VARCHAR(120) NOT NULL REFERENCES students(student_id),
 course_id VARCHAR(120) NOT NULL REFERENCES courses(course_id),
 semester VARCHAR(120) NOT NULL CHECK (LENGTH(TRIM(semester)) > 0),
 score DOUBLE NOT NULL CHECK (score BETWEEN 0 AND 100), PRIMARY KEY (student_id,course_id,semester)
);
CREATE INDEX grades_course_idx ON grades(course_id);
CREATE INDEX enrollments_course_idx ON enrollments(course_id);
CREATE TABLE delete_log (
 audit_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
 student_id VARCHAR(120) NOT NULL, student_name VARCHAR(120) NOT NULL,
 reason VARCHAR(2048) NOT NULL CHECK (LENGTH(TRIM(reason)) > 0), deleted_at VARCHAR(120) NOT NULL
);
INSERT INTO sims_schema (version) VALUES (1);
