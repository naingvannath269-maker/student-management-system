package com.sms.dao;

import com.sms.config.DatabaseConnection;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.sql.*;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AdminDAO {

    public String getNextStudentId() {
        String sql = "SELECT 'STU-' || LPAD(nextval('student_id_seq')::text, 3, '0') AS student_id";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getString("student_id");
            }
        } catch (Exception e) {
            throw new IllegalStateException("Could not generate a student ID.", e);
        }
        throw new IllegalStateException("Could not generate a student ID.");
    }

    public int getStudentCount()  { return getCount("SELECT COUNT(*) FROM students"); }
    public int getTeacherCount()  { return getCount("SELECT COUNT(*) FROM teachers"); }
    public int getSubjectCount()  { return getCount("SELECT COUNT(*) FROM subjects"); }
    public int getEligibleCount() { return getCount("SELECT COUNT(*) FROM semester_results WHERE promotion_status = 'Passed'"); }

    private int getCount(String sql) {
        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            if (rs.next()) return rs.getInt(1);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return 0;
    }

    public ObservableList<Map<String, Object>> getStudentsPerMajor() {
        ObservableList<Map<String, Object>> list = FXCollections.observableArrayList();
        String sql = """
            SELECT m.major_name, COUNT(s.student_id) AS total
            FROM majors m
            LEFT JOIN students s ON m.major_id = s.major_id
            GROUP BY m.major_name
            ORDER BY total DESC
        """;
        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Map<String, Object> row = new HashMap<>();
                row.put("major_name", rs.getString("major_name"));
                row.put("total", rs.getInt("total"));
                list.add(row);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    public ObservableList<Map<String, Object>> getAllStudents() {
        ObservableList<Map<String, Object>> list = FXCollections.observableArrayList();
        String sql = """
            SELECT s.student_id, s.user_id, s.full_name, s.gender, s.date_of_birth,
                   m.major_name, s.current_year, s.current_semester, s.phone, s.email
            FROM students s
            LEFT JOIN majors m ON s.major_id = m.major_id
            ORDER BY s.student_id ASC
        """;
        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Map<String, Object> row = new HashMap<>();
                row.put("student_id", rs.getString("student_id"));
                row.put("user_id", rs.getInt("user_id"));
                row.put("full_name", rs.getString("full_name"));
                row.put("gender", rs.getString("gender"));
                row.put("date_of_birth", rs.getDate("date_of_birth"));
                row.put("major_name", rs.getString("major_name"));
                row.put("current_year", rs.getInt("current_year"));
                row.put("current_semester", rs.getInt("current_semester"));
                row.put("phone", rs.getString("phone"));
                row.put("email", rs.getString("email"));
                list.add(row);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    public boolean insertStudent(String studentId, String fullName, String gender, LocalDate dob,
                                 int majorId, int year, int sem, String phone, String email, String passwordHash) {
        String userSql = "INSERT INTO users (username, password_hash, role) VALUES (?, ?, 'student') RETURNING user_id";
        String stuSql  = """
            INSERT INTO students (student_id, user_id, major_id, full_name, date_of_birth, gender, phone, email, current_year, current_semester)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """;
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);

            int userId;
            try (PreparedStatement psUser = conn.prepareStatement(userSql)) {
                psUser.setString(1, studentId.toLowerCase());
                psUser.setString(2, (passwordHash == null || passwordHash.isBlank()) ? "123456" : passwordHash);
                ResultSet rs = psUser.executeQuery();
                rs.next();
                userId = rs.getInt(1);
            }

            try (PreparedStatement psStu = conn.prepareStatement(stuSql)) {
                psStu.setString(1, studentId);
                psStu.setInt(2, userId);
                psStu.setInt(3, majorId);
                psStu.setString(4, fullName);
                psStu.setDate(5, dob != null ? Date.valueOf(dob) : Date.valueOf(LocalDate.of(2005, 1, 1)));
                psStu.setString(6, gender != null ? gender : "Male");
                psStu.setString(7, phone);
                psStu.setString(8, email);
                psStu.setInt(9, year);
                psStu.setInt(10, sem);
                psStu.executeUpdate();
            }

            conn.commit();
            return true;
        } catch (SQLException e) {
            System.err.println("INSERT STUDENT SQL ERROR: " + e.getMessage());
            try { if (conn != null) conn.rollback(); } catch (SQLException ignored) {}
            return false;
        } finally {
            try { if (conn != null) conn.setAutoCommit(true); } catch (SQLException ignored) {}
        }
    }

    public boolean updateStudent(String studentId, String fullName, String gender, LocalDate dob,
                                 int majorId, int year, int sem, String phone, String email) {
        String sql = """
            UPDATE students
            SET full_name = ?, gender = ?, date_of_birth = ?, major_id = ?,
                current_year = ?, current_semester = ?, phone = ?, email = ?
            WHERE student_id = ?
        """;
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, fullName);
            ps.setString(2, gender);
            ps.setDate(3, dob != null ? Date.valueOf(dob) : null);
            ps.setInt(4, majorId);
            ps.setInt(5, year);
            ps.setInt(6, sem);
            ps.setString(7, phone);
            ps.setString(8, email);
            ps.setString(9, studentId);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean deleteStudent(String studentId, int userId) {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);
            try (PreparedStatement ps1 = conn.prepareStatement("DELETE FROM students WHERE student_id = ?")) {
                ps1.setString(1, studentId);
                ps1.executeUpdate();
            }
            try (PreparedStatement ps2 = conn.prepareStatement("DELETE FROM users WHERE user_id = ?")) {
                ps2.setInt(1, userId);
                ps2.executeUpdate();
            }
            conn.commit();
            return true;
        } catch (SQLException e) {
            try { if (conn != null) conn.rollback(); } catch (SQLException ignored) {}
            return false;
        } finally {
            try { if (conn != null) conn.setAutoCommit(true); } catch (SQLException ignored) {}
        }
    }

    public boolean resetUserPassword(int userId, String newPasswordHash) {
        String sql = "UPDATE users SET password_hash = ? WHERE user_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newPasswordHash);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public ObservableList<Map<String, Object>> getAllTeachers() {
        ObservableList<Map<String, Object>> list = FXCollections.observableArrayList();
        String sql = """
            SELECT t.teacher_id, t.user_id, u.username, t.full_name, t.phone, t.email,
                   COUNT(ts.subject_id) AS class_count
            FROM teachers t
            LEFT JOIN users u ON t.user_id = u.user_id
            LEFT JOIN teacher_subjects ts ON t.teacher_id = ts.teacher_id
            GROUP BY t.teacher_id, t.user_id, u.username, t.full_name, t.phone, t.email
            ORDER BY t.teacher_id ASC
        """;
        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Map<String, Object> row = new HashMap<>();
                row.put("teacher_id", rs.getInt("teacher_id"));
                row.put("user_id", rs.getInt("user_id"));
                row.put("username", rs.getString("username"));
                row.put("full_name", rs.getString("full_name"));
                row.put("phone", rs.getString("phone"));
                row.put("email", rs.getString("email"));
                row.put("class_count", rs.getInt("class_count"));
                list.add(row);
                }
                } catch (Exception e) {
                e.printStackTrace();
                }
                return list;
                }
                public boolean insertTeacher(String username, String passwordHash, String fullName, String phone, String email) {
                String userSql = "INSERT INTO users (username, password_hash, role) VALUES (?, ?, 'teacher') RETURNING user_id";
                String tchSql  = "INSERT INTO teachers (user_id, full_name, phone, email) VALUES (?, ?, ?, ?)";
                Connection conn = null;
                try {
                conn = DatabaseConnection.getConnection();
                conn.setAutoCommit(false);
                int userId;
                try (PreparedStatement psUser = conn.prepareStatement(userSql)) {
                psUser.setString(1, username);
                psUser.setString(2, (passwordHash == null || passwordHash.isBlank()) ? "123456" : passwordHash);
                ResultSet rs = psUser.executeQuery();
                rs.next();
                userId = rs.getInt(1);
                }
                try (PreparedStatement psTch = conn.prepareStatement(tchSql)) {
                psTch.setInt(1, userId);
                psTch.setString(2, fullName);
                psTch.setString(3, phone);
                psTch.setString(4, email);
                psTch.executeUpdate();
                }
                conn.commit();
                return true;
                } catch (SQLException e) {
                System.err.println("INSERT TEACHER SQL ERROR: " + e.getMessage());
                try { if (conn != null) conn.rollback(); } catch (SQLException ignored) {}
                return false;
                } finally {
                try { if (conn != null) conn.setAutoCommit(true); } catch (SQLException ignored) {}
                }
                }
                public boolean updateTeacher(int teacherId, String fullName, String phone, String email) {
                String sql = "UPDATE teachers SET full_name = ?, phone = ?, email = ? WHERE teacher_id = ?";
                try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, fullName);
                ps.setString(2, phone);
                ps.setString(3, email);
                ps.setInt(4, teacherId);
                return ps.executeUpdate() > 0;
                } catch (Exception e) {
                e.printStackTrace();
                return false;
                }
                }
                public ObservableList<Map<String, Object>> getAllAssignments() {
                ObservableList<Map<String, Object>> list = FXCollections.observableArrayList();
                String sql = """
                SELECT ts.teacher_id, ts.subject_id, t.full_name AS teacher_name,
                sub.subject_name, STRING_AGG(DISTINCT m.major_name, ', ' ORDER BY m.major_name) AS major_name,
                sub.year, sub.semester
                FROM teacher_subjects ts
                JOIN teachers t ON ts.teacher_id = t.teacher_id
                JOIN subjects sub ON ts.subject_id = sub.subject_id
                LEFT JOIN subject_majors sm ON sm.subject_id = sub.subject_id
                LEFT JOIN majors m ON m.major_id = sm.major_id
                GROUP BY ts.teacher_id, ts.subject_id, t.full_name, sub.subject_name, sub.year, sub.semester
                ORDER BY t.full_name, sub.year, sub.semester
                """;
                try (Connection conn = DatabaseConnection.getConnection();
                Statement st = conn.createStatement();
                ResultSet rs = st.executeQuery(sql)) {
                while (rs.next()) {
                Map<String, Object> row = new HashMap<>();
                row.put("teacher_id", rs.getInt("teacher_id"));
                row.put("subject_id", rs.getInt("subject_id"));
                row.put("teacher_name", rs.getString("teacher_name"));
                row.put("subject_name", rs.getString("subject_name"));
                row.put("major_name", rs.getString("major_name"));
                row.put("year", rs.getInt("year"));
                row.put("semester", rs.getInt("semester"));
                list.add(row);
                }
                } catch (Exception e) {
                e.printStackTrace();
                }
                return list;
                }
                public boolean assignSubjectToTeacher(int teacherId, int subjectId) {
                String sql = "INSERT INTO teacher_subjects (teacher_id, subject_id) VALUES (?, ?)";
                try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, teacherId);
                ps.setInt(2, subjectId);
                return ps.executeUpdate() > 0;
                } catch (Exception e) {
                e.printStackTrace();
                return false;
                }
                }
                public boolean removeTeacherAssignment(int teacherId, int subjectId) {
                String sql = "DELETE FROM teacher_subjects WHERE teacher_id = ? AND subject_id = ?";
                try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setInt(1, teacherId);
                ps.setInt(2, subjectId);
                return ps.executeUpdate() > 0;
                } catch (Exception e) {
                e.printStackTrace();
                return false;
                }
                }
                public Map<String, Integer> getMajorMap() {
                Map<String, Integer> map = new HashMap<>();
                String sql = "SELECT major_id, major_name FROM majors ORDER BY major_name";
                try (Connection conn = DatabaseConnection.getConnection();
                Statement st = conn.createStatement();
                ResultSet rs = st.executeQuery(sql)) {
                while (rs.next()) {
                map.put(rs.getString("major_name"), rs.getInt("major_id"));
                }
                } catch (Exception e) {
                e.printStackTrace();
                }
                return map;
                }
                public boolean insertMajor(String majorName) {
                String sql = "INSERT INTO majors (major_name) VALUES (?)";
                try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, majorName);
                return ps.executeUpdate() > 0;
                } catch (Exception e) {
                e.printStackTrace();
                return false;
                }
                }
                public boolean renameMajor(int majorId, String newName) {
                String sql = "UPDATE majors SET major_name = ? WHERE major_id = ?";
                try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, newName);
                ps.setInt(2, majorId);
                return ps.executeUpdate() > 0;
                } catch (Exception e) {
                e.printStackTrace();
                return false;
                }
                }
                public ObservableList<Map<String, Object>> getAllSubjects() throws SQLException {
                ObservableList<Map<String, Object>> list = FXCollections.observableArrayList();
                String sql = """
                SELECT sub.subject_id, sub.subject_name, sub.credits, sub.year, sub.semester,
                STRING_AGG(DISTINCT sm.major_id::text, ',' ORDER BY sm.major_id::text) AS major_ids,
                STRING_AGG(DISTINCT m.major_name, ', ' ORDER BY m.major_name) AS major_name
                FROM subjects sub
                LEFT JOIN subject_majors sm ON sm.subject_id = sub.subject_id
                LEFT JOIN majors m ON m.major_id = sm.major_id
                GROUP BY sub.subject_id, sub.subject_name, sub.credits, sub.year, sub.semester
                ORDER BY major_name, sub.year, sub.semester, sub.subject_id
                """;
                try (Connection conn = DatabaseConnection.getConnection();
                Statement st = conn.createStatement();
                ResultSet rs = st.executeQuery(sql)) {
                while (rs.next()) {
                Map<String, Object> row = new HashMap<>();
                row.put("subject_id", rs.getInt("subject_id"));
                row.put("subject_name", rs.getString("subject_name"));
                row.put("credits", rs.getInt("credits"));
                row.put("year", rs.getInt("year"));
                row.put("semester", rs.getInt("semester"));
                row.put("major_ids", rs.getString("major_ids"));
                row.put("major_name", rs.getString("major_name"));
                list.add(row);
                }
                }
                return list;
                }
                public boolean insertSubject(List<Integer> majorIds, String subjectName, int credits, int year, int semester) throws SQLException {
                if (majorIds == null || majorIds.isEmpty()) return false;
                String sql = "INSERT INTO subjects (major_id, subject_name, credits, year, semester) VALUES (?, ?, ?, ?, ?) RETURNING subject_id";
                try (Connection conn = DatabaseConnection.getConnection()) {
                conn.setAutoCommit(false);
                try {
                    int subjectId;
                    try (PreparedStatement ps = conn.prepareStatement(sql)) {
                        ps.setInt(1, majorIds.get(0));
                        ps.setString(2, subjectName);
                        ps.setInt(3, credits);
                        ps.setInt(4, year);
                        ps.setInt(5, semester);
                        try (ResultSet rs = ps.executeQuery()) { rs.next(); subjectId = rs.getInt(1); }
                    }
                    replaceSubjectMajors(conn, subjectId, majorIds);
                    conn.commit();
                    return true;
                } catch (SQLException e) {
                    try { conn.rollback(); } catch (SQLException ignored) { }
                    throw e;
                }
                }
                }
                public boolean updateSubject(int subjectId, List<Integer> majorIds, String subjectName, int credits, int year, int semester) throws SQLException {
                if (majorIds == null || majorIds.isEmpty()) return false;
                String sql = "UPDATE subjects SET major_id = ?, subject_name = ?, credits = ?, year = ?, semester = ? WHERE subject_id = ?";
                try (Connection conn = DatabaseConnection.getConnection()) {
                conn.setAutoCommit(false);
                try {
                    int updated;
                    try (PreparedStatement ps = conn.prepareStatement(sql)) {
                        ps.setInt(1, majorIds.get(0));
                        ps.setString(2, subjectName);
                        ps.setInt(3, credits);
                        ps.setInt(4, year);
                        ps.setInt(5, semester);
                        ps.setInt(6, subjectId);
                        updated = ps.executeUpdate();
                    }
                    if (updated > 0) replaceSubjectMajors(conn, subjectId, majorIds);
                    conn.commit();
                    return updated > 0;
                } catch (SQLException e) {
                    try { conn.rollback(); } catch (SQLException ignored) { }
                    throw e;
                }
                }
                }

                private void replaceSubjectMajors(Connection conn, int subjectId, List<Integer> majorIds) throws SQLException {
                    try (PreparedStatement delete = conn.prepareStatement("DELETE FROM subject_majors WHERE subject_id = ?")) {
                        delete.setInt(1, subjectId);
                        delete.executeUpdate();
                    }
                    try (PreparedStatement insert = conn.prepareStatement("INSERT INTO subject_majors (subject_id, major_id) VALUES (?, ?)")) {
                        for (Integer majorId : majorIds.stream().distinct().toList()) {
                            insert.setInt(1, subjectId);
                            insert.setInt(2, majorId);
                            insert.addBatch();
                        }
                        insert.executeBatch();
                    }
                }
                public ObservableList<Map<String, Object>> getSemesterResults(Integer yearFilter, Integer semFilter, String statusFilter) {
                ObservableList<Map<String, Object>> list = FXCollections.observableArrayList();
                StringBuilder sql = new StringBuilder("""
                SELECT sr.result_id, sr.student_id, s.full_name, m.major_name,
                sr.year, sr.semester, sr.semester_avg, sr.gpa, sr.promotion_status
                FROM semester_results sr
                JOIN students s ON sr.student_id = s.student_id
                LEFT JOIN majors m ON s.major_id = m.major_id
                WHERE 1=1
                """);
                if (yearFilter != null) sql.append(" AND sr.year = ").append(yearFilter);
                if (semFilter != null)  sql.append(" AND sr.semester = ").append(semFilter);
                if (statusFilter != null && !statusFilter.equals("All")) {
                sql.append(" AND sr.promotion_status = '").append(statusFilter).append("'");
                }
                sql.append(" ORDER BY sr.student_id ASC");
                try (Connection conn = DatabaseConnection.getConnection();
                Statement st = conn.createStatement();
                ResultSet rs = st.executeQuery(sql.toString())) {
                while (rs.next()) {
                Map<String, Object> row = new HashMap<>();
                row.put("result_id", rs.getInt("result_id"));
                row.put("student_id", rs.getString("student_id"));
                row.put("full_name", rs.getString("full_name"));
                row.put("major_name", rs.getString("major_name"));
                row.put("year", rs.getInt("year"));
                row.put("semester", rs.getInt("semester"));
                row.put("semester_avg", rs.getDouble("semester_avg"));
                row.put("gpa", rs.getDouble("gpa"));
                row.put("promotion_status", rs.getString("promotion_status"));
                list.add(row);
                }
                } catch (Exception e) {
                e.printStackTrace();
                }
                return list;
                }
                public boolean promoteSingleStudent(String studentId, int year, int semester) {
                String updateStuSql;
                String updateResSql;
                if (semester == 1) {
                updateStuSql = "UPDATE students SET current_semester = 2 WHERE student_id = ?";
                updateResSql = "UPDATE semester_results SET promotion_status = 'Promoted' WHERE student_id = ? AND year = ? AND semester = ?";
                } else if (year < 4) {
                updateStuSql = "UPDATE students SET current_year = current_year + 1, current_semester = 1 WHERE student_id = ?";
                updateResSql = "UPDATE semester_results SET promotion_status = 'Promoted' WHERE student_id = ? AND year = ? AND semester = ?";
                } else {
                updateStuSql = null;
                updateResSql = "UPDATE semester_results SET promotion_status = 'Graduated' WHERE student_id = ? AND year = ? AND semester = ?";
                }
                Connection conn = null;
                try {
                conn = DatabaseConnection.getConnection();
                conn.setAutoCommit(false);
                if (updateStuSql != null) {
                try (PreparedStatement ps1 = conn.prepareStatement(updateStuSql)) {
                ps1.setString(1, studentId);
                ps1.executeUpdate();
                }
                }
                try (PreparedStatement ps2 = conn.prepareStatement(updateResSql)) {
                ps2.setString(1, studentId);
                ps2.setInt(2, year);
                ps2.setInt(3, semester);
                ps2.executeUpdate();
                }
                conn.commit();
                return true;
                } catch (SQLException e) {
                try { if (conn != null) conn.rollback(); } catch (SQLException ignored) {}
                return false;
                } finally {
                try { if (conn != null) conn.setAutoCommit(true); } catch (SQLException ignored) {}
                }
                }
                public boolean repeatSingleStudent(String studentId, int year, int semester) {
                String sql = "UPDATE semester_results SET promotion_status = 'In Progress' WHERE student_id = ? AND year = ? AND semester = ?";
                try (Connection conn = DatabaseConnection.getConnection();
                PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, studentId);
                ps.setInt(2, year);
                ps.setInt(3, semester);
                return ps.executeUpdate() > 0;
                } catch (Exception e) {
                e.printStackTrace();
                return false;
                }
                }
                public int batchPromoteEligibleStudents(int year, int semester) {
                String updateStuSql;
                String updateResSql;
                if (semester == 1) {
                updateStuSql = """
                UPDATE students SET current_semester = 2
                WHERE current_year = ? AND current_semester = 1
                AND student_id IN (
                SELECT student_id FROM semester_results
                WHERE year = ? AND semester = 1 AND promotion_status = 'Passed'
                )
                """;
                updateResSql = "UPDATE semester_results SET promotion_status = 'Promoted' WHERE year = ? AND semester = 1 AND promotion_status = 'Passed'";
                } else if (year < 4) {
                updateStuSql = """
                UPDATE students SET current_year = current_year + 1, current_semester = 1
                WHERE current_year = ? AND current_semester = 2
                AND student_id IN (
                SELECT student_id FROM semester_results
                WHERE year = ? AND semester = 2 AND promotion_status = 'Passed'
                )
                """;
                updateResSql = "UPDATE semester_results SET promotion_status = 'Promoted' WHERE year = ? AND semester = 2 AND promotion_status = 'Passed'";
                } else {
                updateStuSql = null;
                updateResSql = "UPDATE semester_results SET promotion_status = 'Graduated' WHERE year = ? AND semester = 2 AND promotion_status = 'Passed'";
                }
                Connection conn = null;
                try {
                conn = DatabaseConnection.getConnection();
                conn.setAutoCommit(false);
                if (updateStuSql != null) {
                try (PreparedStatement ps1 = conn.prepareStatement(updateStuSql)) {
                ps1.setInt(1, year);
                ps1.setInt(2, year);
                ps1.executeUpdate();
                }
                }
                int updated;
                try (PreparedStatement ps2 = conn.prepareStatement(updateResSql)) {
                ps2.setInt(1, year);
                updated = ps2.executeUpdate();
                }
                conn.commit();
                return updated;
                } catch (SQLException e) {
                try { if (conn != null) conn.rollback(); } catch (SQLException ignored) {}
                return 0;
                } finally {
                try { if (conn != null) conn.setAutoCommit(true); } catch (SQLException ignored) {}
                }
                }
                
                public void recalculateSemesterResults() {
                    String sql = """
                        INSERT INTO semester_results (student_id, year, semester, semester_avg, gpa, promotion_status)
                        SELECT
                            sc.student_id,
                            sc.year,
                            sc.semester,
                            ROUND(AVG(sc.total_score)::numeric, 2) AS semester_avg,
                            ROUND((
                                SUM(
                                    CASE sc.letter_grade
                                        WHEN 'A'  THEN 4.0
                                        WHEN 'B+' THEN 3.5
                                        WHEN 'B'  THEN 3.0
                                        WHEN 'C+' THEN 2.5
                                        WHEN 'C'  THEN 2.0
                                        WHEN 'D'  THEN 1.0
                                        ELSE 0.0
                                    END * sub.credits
                                ) / NULLIF(SUM(sub.credits), 0)
                            )::numeric, 2) AS gpa,
                            CASE
                                WHEN MIN(sc.total_score) < 50.0 OR AVG(sc.total_score) < 50.0 THEN 'Failed'
                                ELSE 'Passed'
                            END AS promotion_status
                        FROM scores sc
                        JOIN subjects sub ON sc.subject_id = sub.subject_id
                        GROUP BY sc.student_id, sc.year, sc.semester
                        ON CONFLICT (student_id, year, semester)
                        DO UPDATE SET
                            semester_avg     = EXCLUDED.semester_avg,
                            gpa              = EXCLUDED.gpa,
                            promotion_status = CASE
                                WHEN semester_results.promotion_status IN ('Promoted', 'Graduated')
                                    THEN semester_results.promotion_status
                                ELSE EXCLUDED.promotion_status
                            END
                    """;
                    try (Connection conn = DatabaseConnection.getConnection();
                         Statement st = conn.createStatement()) {
                        st.executeUpdate(sql);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }

                public boolean deleteTeacher(int teacherId) {
                    String getUserSql = "SELECT user_id FROM teachers WHERE teacher_id = ?";
                    String delAssignSql = "DELETE FROM teacher_subjects WHERE teacher_id = ?";
                    String delTeacherSql = "DELETE FROM teachers WHERE teacher_id = ?";
                    String delUserSql = "DELETE FROM users WHERE user_id = ?";

                    try (Connection conn = DatabaseConnection.getConnection()) {
                        conn.setAutoCommit(false);
                        try {
                            Integer userId = null;
                            try (PreparedStatement ps = conn.prepareStatement(getUserSql)) {
                                ps.setInt(1, teacherId);
                                try (ResultSet rs = ps.executeQuery()) {
                                    if (rs.next()) {
                                        userId = rs.getInt("user_id");
                                    }
                                }
                            }

                            // 1. Delete teacher's subject assignments
                            try (PreparedStatement ps = conn.prepareStatement(delAssignSql)) {
                                ps.setInt(1, teacherId);
                                ps.executeUpdate();
                            }

                            // 2. Delete teacher record
                            try (PreparedStatement ps = conn.prepareStatement(delTeacherSql)) {
                                ps.setInt(1, teacherId);
                                ps.executeUpdate();
                            }

                            // 3. Delete user login account
                            if (userId != null && userId > 0) {
                                try (PreparedStatement ps = conn.prepareStatement(delUserSql)) {
                                    ps.setInt(1, userId);
                                    ps.executeUpdate();
                                }
                            }

                            conn.commit();
                            return true;
                        } catch (SQLException e) {
                            conn.rollback();
                            e.printStackTrace();
                            return false;
                        }
                    } catch (SQLException e) {
                        e.printStackTrace();
                        return false;
                    }
                }

                public boolean deleteSubject(int subjectId) {
                    // Check if any teacher is assigned or any score exists for this subject
                    String checkAssignSql = "SELECT COUNT(*) FROM teacher_subjects WHERE subject_id = ?";
                    String checkScoresSql = "SELECT COUNT(*) FROM scores WHERE subject_id = ?";
                    String delSubjectMajorsSql = "DELETE FROM subject_majors WHERE subject_id = ?";
                    String delSubjectSql = "DELETE FROM subjects WHERE subject_id = ?";

                    try (Connection conn = DatabaseConnection.getConnection()) {
                        // 1. Block if assigned to a teacher
                        try (PreparedStatement ps = conn.prepareStatement(checkAssignSql)) {
                            ps.setInt(1, subjectId);
                            try (ResultSet rs = ps.executeQuery()) {
                                if (rs.next() && rs.getInt(1) > 0) {
                                    return false;
                                }
                            }
                        }

                        // 2. Block if student scores exist
                        try (PreparedStatement ps = conn.prepareStatement(checkScoresSql)) {
                            ps.setInt(1, subjectId);
                            try (ResultSet rs = ps.executeQuery()) {
                                if (rs.next() && rs.getInt(1) > 0) {
                                    return false;
                                }
                            }
                        }

                        // 3. Safe to delete
                        conn.setAutoCommit(false);
                        try {
                            try (PreparedStatement ps = conn.prepareStatement(delSubjectMajorsSql)) {
                                ps.setInt(1, subjectId);
                                ps.executeUpdate();
                            }
                            try (PreparedStatement ps = conn.prepareStatement(delSubjectSql)) {
                                ps.setInt(1, subjectId);
                                ps.executeUpdate();
                            }
                            conn.commit();
                            return true;
                        } catch (SQLException e) {
                            conn.rollback();
                            e.printStackTrace();
                            return false;
                        }
                    } catch (SQLException e) {
                        e.printStackTrace();
                        return false;
                    }
                }




                }
