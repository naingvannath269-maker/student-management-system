CREATE DATABASE student_management_db;
\c student_management_db;

-- 1. USERS (Admin, Teacher, Student authentication)
CREATE TABLE users (
    user_id SERIAL PRIMARY KEY,
    username VARCHAR(50) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL CHECK (role IN ('admin', 'teacher', 'student'))
);

-- 2. MAJORS
CREATE TABLE majors (
    major_id SERIAL PRIMARY KEY,
    major_name VARCHAR(100) UNIQUE NOT NULL
);

-- 3. TEACHERS
CREATE TABLE teachers (
    teacher_id SERIAL PRIMARY KEY,
    user_id INT UNIQUE REFERENCES users(user_id) ON DELETE CASCADE,
    full_name VARCHAR(100) NOT NULL,
    phone VARCHAR(20),
    email VARCHAR(100)
);

-- 4. STUDENTS
CREATE SEQUENCE student_id_seq START WITH 1;

CREATE TABLE students (
    student_id VARCHAR(20) PRIMARY KEY
        DEFAULT ('STU-' || LPAD(nextval('student_id_seq')::text, 3, '0')),
    user_id INT UNIQUE REFERENCES users(user_id) ON DELETE CASCADE,
    major_id INT REFERENCES majors(major_id),
    full_name VARCHAR(100) NOT NULL,
    date_of_birth DATE,
    gender VARCHAR(10),
    phone VARCHAR(20),
    email VARCHAR(100),
    current_year INT DEFAULT 1,
    current_semester INT DEFAULT 1
);

-- 5. SUBJECTS
CREATE TABLE subjects (
    subject_id SERIAL PRIMARY KEY,
    major_id INT REFERENCES majors(major_id),
    subject_name VARCHAR(100) NOT NULL,
    credits INT NOT NULL,
    year INT NOT NULL,
    semester INT NOT NULL
);

-- A subject may be shared by any number of majors.
CREATE TABLE subject_majors (
    subject_id INT NOT NULL REFERENCES subjects(subject_id) ON DELETE CASCADE,
    major_id INT NOT NULL REFERENCES majors(major_id) ON DELETE CASCADE,
    PRIMARY KEY (subject_id, major_id)
);

-- 6. TEACHER_SUBJECTS (Many-to-Many Junction)
CREATE TABLE teacher_subjects (
    teacher_id INT REFERENCES teachers(teacher_id) ON DELETE CASCADE,
    subject_id INT REFERENCES subjects(subject_id) ON DELETE CASCADE,
    PRIMARY KEY (teacher_id, subject_id)
);

-- 7. SCORES
CREATE TABLE scores (
    score_id SERIAL PRIMARY KEY,
    student_id VARCHAR(20) REFERENCES students(student_id) ON DELETE CASCADE,
    subject_id INT REFERENCES subjects(subject_id) ON DELETE CASCADE,
    teacher_id INT REFERENCES teachers(teacher_id),
    year INT NOT NULL,
    semester INT NOT NULL,
    attendance FLOAT DEFAULT 0,
    quiz FLOAT DEFAULT 0,
    assignment FLOAT DEFAULT 0,
    semester_score FLOAT DEFAULT 0,
    final_exam FLOAT DEFAULT 0,
    total_score FLOAT DEFAULT 0,
    letter_grade VARCHAR(5),
    result VARCHAR(20),
    UNIQUE (student_id, subject_id, year, semester)
);

-- 8. SEMESTER_RESULTS
CREATE TABLE semester_results (
    result_id SERIAL PRIMARY KEY,
    student_id VARCHAR(20) REFERENCES students(student_id) ON DELETE CASCADE,
    year INT NOT NULL,
    semester INT NOT NULL,
    semester_avg FLOAT,
    gpa FLOAT,
    promotion_status VARCHAR(50),
    UNIQUE (student_id, year, semester)
);


-- ============================================================================
-- SAMPLE SEED DATA (Matches your exact schema)
-- ============================================================================

-- 1. MAJORS (insert first because student/subject rows reference these IDs)
INSERT INTO majors (major_name) VALUES
('Computer Science'),
('Information Technology');

-- 2. USERS (the admin credentials below are for local demonstration only)
INSERT INTO users (username, password_hash, role) VALUES 
('admin', 'admin123', 'admin'),
('ms_nita', '1111', 'teacher'),      -- user_id = 2
('mr_nath', '2222', 'teacher'),      -- user_id = 3
('S001', 'student123', 'student'),    -- user_id = 4
('S002', 'student123', 'student');    -- user_id = 5

-- 3. TEACHERS
INSERT INTO teachers (user_id, full_name, phone, email) VALUES 
(2, 'Mr. Keo Visal', '012345678', 'visal@university.edu.kh'),     -- teacher_id = 1
(3, 'Ms. Chan Bopha', '017888999', 'bopha@university.edu.kh');   -- teacher_id = 2

-- 4. STUDENTS (major_id 1 = Computer Science, 2 = Information Technology)
INSERT INTO students (student_id, user_id, major_id, full_name, date_of_birth, gender, phone, email, current_year, current_semester) VALUES 
('S001', 4, 1, 'Sok Dara', '2005-05-12', 'Male', '098765432', 'dara@student.edu.kh', 1, 1),
('S002', 5, 2, 'Lim Leakhena', '2005-09-20', 'Female', '096112233', 'leakhena@student.edu.kh', 1, 1);

-- Continue after any explicitly inserted sample IDs.
SELECT setval(
    'student_id_seq',
    COALESCE((SELECT MAX(substring(student_id FROM '[0-9]+$')::BIGINT)
              FROM students WHERE student_id ~ '^(STU-|S)[0-9]+$'), 0) + 1,
    false
);

-- 5. SUBJECTS
INSERT INTO subjects (major_id, subject_name, credits, year, semester) VALUES 
(1, 'Java Programming', 4, 1, 1),      -- subject_id = 1
(1, 'Database Systems', 3, 1, 1),      -- subject_id = 2
(2, 'Web Development', 3, 1, 1);       -- subject_id = 3

INSERT INTO subject_majors (subject_id, major_id)
SELECT subject_id, major_id FROM subjects WHERE major_id IS NOT NULL;

-- 6. TEACHER_SUBJECTS (Assign subjects to teachers)
INSERT INTO teacher_subjects (teacher_id, subject_id) VALUES 
(1, 1),
(2, 2),
(2, 3);

-- 7. SCORES (Sample 4-part weighted grades for S001)
INSERT INTO scores (student_id, subject_id, teacher_id, year, semester, attendance, quiz, assignment, semester_score, final_exam, total_score, letter_grade, result) VALUES
('S001', 1, 1, 1, 1, 90, 85, 88, 90, 86, 87.50, 'A', 'PASS'),
('S001', 2, 2, 1, 1, 85, 80, 82, 80, 84, 82.50, 'B+', 'PASS');

-- 8. SEMESTER_RESULTS
INSERT INTO semester_results (student_id, year, semester, semester_avg, gpa, promotion_status) VALUES 
('S001', 1, 1, 85.36, 3.79, 'PASSED');
