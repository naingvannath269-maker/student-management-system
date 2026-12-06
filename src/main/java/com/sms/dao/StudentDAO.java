package com.sms.dao;
import org.mindrot.jbcrypt.BCrypt;
import com.sms.config.DatabaseConnection;
import com.sms.model.Student;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class StudentDAO {

    private static final String BASE_SELECT =
            "SELECT s.student_id, s.user_id, s.major_id, m.major_name, s.full_name, " +
            "s.date_of_birth, s.gender, s.phone, s.email, s.current_year, s.current_semester " +
            "FROM students s " +
            "JOIN majors m ON s.major_id = m.major_id ";

    /** Used after login: find the student profile that belongs to a USERS row. */
    public Student findByUserId(int userId) {
        String sql = BASE_SELECT + "WHERE s.user_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public Student findById(String studentId) {
        String sql = BASE_SELECT + "WHERE s.student_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, studentId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public List<Student> getAllStudents() {
        List<Student> list = new ArrayList<>();
        String sql = BASE_SELECT + "ORDER BY s.student_id";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    /** Students of one class: used by the teacher to list who to score. */
    public List<Student> getStudentsByMajorAndTerm(int majorId, int year, int semester) {
        List<Student> list = new ArrayList<>();
        String sql = BASE_SELECT +
                "WHERE s.major_id = ? AND s.current_year = ? AND s.current_semester = ? " +
                "ORDER BY s.full_name";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, majorId);
            ps.setInt(2, year);
            ps.setInt(3, semester);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    /** Insert the student profile. The USERS row must already exist (userId). */
    public boolean insert(Student s) {
        String sql = "INSERT INTO students (student_id, user_id, major_id, full_name, date_of_birth, " +
                     "gender, phone, email, current_year, current_semester) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, s.getStudentId());
            ps.setInt(2, s.getUserId());
            ps.setInt(3, s.getMajorId());
            ps.setString(4, s.getFullName());
            ps.setDate(5, s.getDateOfBirth() == null ? null : Date.valueOf(s.getDateOfBirth()));
            ps.setString(6, s.getGender());
            ps.setString(7, s.getPhone());
            ps.setString(8, s.getEmail());
            ps.setInt(9, s.getCurrentYear());
            ps.setInt(10, s.getCurrentSemester());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean update(Student s) {
        String sql = "UPDATE students SET major_id = ?, full_name = ?, date_of_birth = ?, gender = ?, " +
                     "phone = ?, email = ?, current_year = ?, current_semester = ? WHERE student_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, s.getMajorId());
            ps.setString(2, s.getFullName());
            ps.setDate(3, s.getDateOfBirth() == null ? null : Date.valueOf(s.getDateOfBirth()));
            ps.setString(4, s.getGender());
            ps.setString(5, s.getPhone());
            ps.setString(6, s.getEmail());
            ps.setInt(7, s.getCurrentYear());
            ps.setInt(8, s.getCurrentSemester());
            ps.setString(9, s.getStudentId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /** Used by the "Promote Passed Students" logic. */
    public boolean updateTerm(String studentId, int year, int semester) {
        String sql = "UPDATE students SET current_year = ?, current_semester = ? WHERE student_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, year);
            ps.setInt(2, semester);
            ps.setString(3, studentId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    /** Deletes the student profile only. Delete the USERS row too if you want to remove the login. */
    public boolean delete(String studentId) {
        String sql = "DELETE FROM students WHERE student_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, studentId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    private Student mapRow(ResultSet rs) throws SQLException {
        Date dob = rs.getDate("date_of_birth");
        return new Student(
                rs.getString("student_id"),
                rs.getInt("user_id"),
                rs.getInt("major_id"),
                rs.getString("major_name"),
                rs.getString("full_name"),
                dob == null ? null : dob.toLocalDate(),
                rs.getString("gender"),
                rs.getString("phone"),
                rs.getString("email"),
                rs.getInt("current_year"),
                rs.getInt("current_semester"));
    }
    
    public static boolean changePassword(String studentId, String currentPassword, String newPassword) throws SQLException {
        String checkSql = """
            SELECT u.user_id, u.password_hash
            FROM users u
            JOIN students s ON s.user_id = u.user_id
            WHERE s.student_id = ?
        """;
        String updateSql = "UPDATE users SET password_hash = ? WHERE user_id = ?";

        try (Connection conn = DatabaseConnection.getConnection()) {
            int userId = -1;
            try (PreparedStatement ps = conn.prepareStatement(checkSql)) {
                ps.setString(1, studentId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) return false;
                    userId = rs.getInt("user_id");
                    String storedPassword = rs.getString("password_hash");
                    boolean matches = storedPassword != null &&
                            (storedPassword.startsWith("$2")
                                    ? BCrypt.checkpw(currentPassword, storedPassword)
                                    : storedPassword.equals(currentPassword));
                    if (!matches) return false;
                }
            }

            String newHashed = BCrypt.hashpw(newPassword, BCrypt.gensalt());
            try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                ps.setString(1, newHashed);
                ps.setInt(2, userId);
                return ps.executeUpdate() > 0;
            }
        }
    }
}