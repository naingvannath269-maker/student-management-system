-- Run once on an existing student_management_db.
CREATE TABLE IF NOT EXISTS subject_majors (
    subject_id INT NOT NULL REFERENCES subjects(subject_id) ON DELETE CASCADE,
    major_id INT NOT NULL REFERENCES majors(major_id) ON DELETE CASCADE,
    PRIMARY KEY (subject_id, major_id)
);

-- Keep every subject's current major as its initial association.
INSERT INTO subject_majors (subject_id, major_id)
SELECT subject_id, major_id
FROM subjects
WHERE major_id IS NOT NULL
ON CONFLICT (subject_id, major_id) DO NOTHING;
