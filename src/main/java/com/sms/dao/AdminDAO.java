package com.sms.dao;

import com.sms.config.DatabaseConnection;
import com.sms.model.Student;
import org.mindrot.jbcrypt.BCrypt;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** Database operations used by the administrator dashboard. */
public class AdminDAO {

    public int countStudents() throws SQLException { return count("students"); }
    public int countTeachers() throws SQLException { return count("teachers"); }
    public int countMajors() throws SQLException { return count("majors"); }

    private int count(String table) throws SQLException {
        String sql = "SELECT COUNT(*) FROM " + table;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    public List<MajorRecord> getMajors() throws SQLException {
        List<MajorRecord> result = new ArrayList<>();
        String sql = "SELECT major_id, major_name FROM majors ORDER BY major_name";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) result.add(new MajorRecord(rs.getInt("major_id"), rs.getString("major_name")));
        }
        return result;
    }

    public void addMajor(String name) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("INSERT INTO majors (major_name) VALUES (?)")) {
            ps.setString(1, name.trim());
            ps.executeUpdate();
        }
    }

    public void deleteMajor(int majorId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM majors WHERE major_id = ?")) {
            ps.setInt(1, majorId);
            ps.executeUpdate();
        }
    }

    public List<Student> getStudents() throws SQLException {
        List<Student> result = new ArrayList<>();
        String sql = "SELECT s.student_id, s.user_id, s.major_id, COALESCE(m.major_name, 'Unassigned') major_name, " +
                "s.full_name, s.date_of_birth, s.gender, s.phone, s.email, s.current_year, s.current_semester " +
                "FROM students s LEFT JOIN majors m ON m.major_id = s.major_id ORDER BY s.student_id";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Date dob = rs.getDate("date_of_birth");
                result.add(new Student(rs.getString("student_id"), rs.getInt("user_id"), rs.getInt("major_id"),
                        rs.getString("major_name"), rs.getString("full_name"), dob == null ? null : dob.toLocalDate(),
                        rs.getString("gender"), rs.getString("phone"), rs.getString("email"),
                        rs.getInt("current_year"), rs.getInt("current_semester")));
            }
        }
        return result;
    }

    public void addStudent(Student student, String username, String password) throws SQLException {
        String userSql = "INSERT INTO users (username, password_hash, role) VALUES (?, ?, 'student') RETURNING user_id";
        String studentSql = "INSERT INTO students (student_id, user_id, major_id, full_name, date_of_birth, gender, " +
                "phone, email, current_year, current_semester) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int userId = insertUser(conn, userSql, username, password);
                try (PreparedStatement ps = conn.prepareStatement(studentSql)) {
                    bindStudent(ps, student, userId);
                    ps.executeUpdate();
                }
                conn.commit();
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public void updateStudent(Student student, String newPassword) throws SQLException {
        String sql = "UPDATE students SET major_id=?, full_name=?, date_of_birth=?, gender=?, phone=?, email=?, " +
                "current_year=?, current_semester=? WHERE student_id=?";
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setInt(1, student.getMajorId());
                    ps.setString(2, student.getFullName());
                    ps.setDate(3, student.getDateOfBirth() == null ? null : Date.valueOf(student.getDateOfBirth()));
                    ps.setString(4, student.getGender());
                    ps.setString(5, student.getPhone());
                    ps.setString(6, student.getEmail());
                    ps.setInt(7, student.getCurrentYear());
                    ps.setInt(8, student.getCurrentSemester());
                    ps.setString(9, student.getStudentId());
                    ps.executeUpdate();
                }
                if (newPassword != null && !newPassword.isBlank()) {
                    updatePassword(conn, student.getUserId(), newPassword);
                }
                conn.commit();
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public void deleteStudent(String studentId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "DELETE FROM users WHERE user_id=(SELECT user_id FROM students WHERE student_id=?) AND role='student'")) {
            ps.setString(1, studentId);
            // Deleting the linked user cascades through the student profile and its scores.
            ps.executeUpdate();
        }
    }

    private void bindStudent(PreparedStatement ps, Student s, int userId) throws SQLException {
        ps.setString(1, s.getStudentId());
        ps.setInt(2, userId);
        ps.setInt(3, s.getMajorId());
        ps.setString(4, s.getFullName());
        ps.setDate(5, s.getDateOfBirth() == null ? null : Date.valueOf(s.getDateOfBirth()));
        ps.setString(6, s.getGender());
        ps.setString(7, s.getPhone());
        ps.setString(8, s.getEmail());
        ps.setInt(9, s.getCurrentYear());
        ps.setInt(10, s.getCurrentSemester());
    }

    public List<TeacherRecord> getTeachers() throws SQLException {
        List<TeacherRecord> result = new ArrayList<>();
        String sql = "SELECT t.teacher_id, t.user_id, u.username, t.full_name, t.phone, t.email " +
                "FROM teachers t JOIN users u ON u.user_id=t.user_id ORDER BY t.full_name";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) result.add(new TeacherRecord(rs.getInt("teacher_id"), rs.getInt("user_id"),
                    rs.getString("username"), rs.getString("full_name"), rs.getString("phone"), rs.getString("email")));
        }
        return result;
    }

    public void addTeacher(TeacherRecord teacher, String password) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int userId = insertUser(conn,
                        "INSERT INTO users (username, password_hash, role) VALUES (?, ?, 'teacher') RETURNING user_id",
                        teacher.getUsername(), password);
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO teachers (user_id, full_name, phone, email) VALUES (?, ?, ?, ?)")) {
                    ps.setInt(1, userId);
                    ps.setString(2, teacher.getFullName());
                    ps.setString(3, teacher.getPhone());
                    ps.setString(4, teacher.getEmail());
                    ps.executeUpdate();
                }
                conn.commit();
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public void updateTeacher(TeacherRecord teacher, String newPassword) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement ps = conn.prepareStatement(
                        "UPDATE teachers SET full_name=?, phone=?, email=? WHERE teacher_id=?")) {
                    ps.setString(1, teacher.getFullName());
                    ps.setString(2, teacher.getPhone());
                    ps.setString(3, teacher.getEmail());
                    ps.setInt(4, teacher.getTeacherId());
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement("UPDATE users SET username=? WHERE user_id=?")) {
                    ps.setString(1, teacher.getUsername());
                    ps.setInt(2, teacher.getUserId());
                    ps.executeUpdate();
                }
                if (newPassword != null && !newPassword.isBlank()) updatePassword(conn, teacher.getUserId(), newPassword);
                conn.commit();
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public void deleteTeacher(int userId) throws SQLException {
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM users WHERE user_id=? AND role='teacher'")) {
            ps.setInt(1, userId);
            ps.executeUpdate(); // teacher and assignments cascade from users/teachers
        }
    }

    private int insertUser(Connection conn, String sql, String username, String password) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username.trim());
            ps.setString(2, BCrypt.hashpw(password, BCrypt.gensalt()));
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private void updatePassword(Connection conn, int userId, String password) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("UPDATE users SET password_hash=? WHERE user_id=?")) {
            ps.setString(1, BCrypt.hashpw(password, BCrypt.gensalt()));
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }

    public static class MajorRecord {
        private final int majorId;
        private final String majorName;
        public MajorRecord(int majorId, String majorName) { this.majorId = majorId; this.majorName = majorName; }
        public int getMajorId() { return majorId; }
        public String getMajorName() { return majorName; }
        @Override public String toString() { return majorName; }
    }

    public static class TeacherRecord {
        private final int teacherId;
        private final int userId;
        private final String username;
        private final String fullName;
        private final String phone;
        private final String email;
        public TeacherRecord(int teacherId, int userId, String username, String fullName, String phone, String email) {
            this.teacherId = teacherId; this.userId = userId; this.username = username;
            this.fullName = fullName; this.phone = phone; this.email = email;
        }
        public int getTeacherId() { return teacherId; }
        public int getUserId() { return userId; }
        public String getUsername() { return username; }
        public String getFullName() { return fullName; }
        public String getPhone() { return phone; }
        public String getEmail() { return email; }
    }
}
