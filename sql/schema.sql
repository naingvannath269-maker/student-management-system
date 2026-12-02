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
CREATE TABLE students (
    student_id VARCHAR(20) PRIMARY KEY,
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

-- Seed Default Admin & Sample Data
INSERT INTO users (username, password_hash, role) VALUES ('admin', 'admin123', 'admin');
INSERT INTO majors (major_name) VALUES ('Computer Science'), ('Information Technology');