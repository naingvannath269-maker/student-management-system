-- Run on an existing student_management_db to install or update the student ID format.
CREATE SEQUENCE IF NOT EXISTS student_id_seq START WITH 1;

ALTER TABLE students
    ALTER COLUMN student_id
    SET DEFAULT ('STU-' || LPAD(nextval('student_id_seq')::text, 3, '0'));

-- Preserve existing S-prefixed numeric IDs and continue from the next number.
SELECT setval(
    'student_id_seq',
    COALESCE((SELECT MAX(substring(student_id FROM '[0-9]+$')::BIGINT)
              FROM students WHERE student_id ~ '^(STU-|S)[0-9]+$'), 0) + 1,
    false
);
