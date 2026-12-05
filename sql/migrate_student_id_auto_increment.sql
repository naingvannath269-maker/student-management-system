-- Run once on an existing student_management_db to make student IDs sequence-backed.
CREATE SEQUENCE IF NOT EXISTS student_id_seq START WITH 1;

ALTER TABLE students
    ALTER COLUMN student_id
    SET DEFAULT ('S' || LPAD(nextval('student_id_seq')::text, 3, '0'));

-- Preserve existing S-prefixed numeric IDs and continue from the next number.
SELECT setval(
    'student_id_seq',
    COALESCE((SELECT MAX(substring(student_id FROM 2)::BIGINT)
              FROM students WHERE student_id ~ '^S[0-9]+$'), 0) + 1,
    false
);
