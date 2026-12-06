package com.sms.dao;
import java.sql.Connection;
import org.mindrot.jbcrypt.BCrypt;
import com.sms.model.TeacherSubject;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.ArrayList;

import com.sms.config.DatabaseConnection;
import com.sms.model.Score;
import com.sms.model.Teacher;
public class TeacherDAO {

	//Fetch teacher profile by user_id (return Teacher extending Person
	public static Teacher getTeacherByUserId(int userId) throws SQLException{
		String sql="SELECT teacher_id, user_id, full_name, phone, email FROM teachers WHERE user_id=?";
		try (Connection conn=DatabaseConnection.getConnection();
				PreparedStatement ps=conn.prepareStatement(sql)){
			ps.setInt(1,  userId);
			ResultSet rs=ps.executeQuery();
			if(rs.next()) {
				return new Teacher(
						rs.getInt("teacher_id"),
						rs.getInt("user_id"),
						rs.getString("full_name"),
						rs.getString("phone"),
						rs.getString("email")
						);
						
			}
		}
		return null;
	}
	
	
	//Fetch all subjects assigned to a teacher (via teacher_subjects) + students/graded counts
	public static List<TeacherSubject> getTeacherSubject(int teacherId) throws SQLException{
		List<TeacherSubject> list = new ArrayList<>();
		String sql="""
				SELECT sub.subject_id, sub.subject_name, m.major_name, sub.credits, sub.year,sub.semester,
				COUNT(DISTINCT st.student_id) AS total_students,
				COUNT(DISTINCT sc.student_id) AS graded_students
				FROM subjects sub 
				JOIN teacher_subjects ts ON sub.subject_id = ts.subject_id
				JOIN subject_majors sm ON sm.subject_id = sub.subject_id
				JOIN majors m ON sm.major_id = m.major_id
				LEFT JOIN students st ON st.major_id = sm.major_id
					AND st.current_year = sub.year AND st.current_semester=sub.semester
				LEFT JOIN scores sc ON sc.subject_id = sub.subject_id
					AND sc.student_id = st.student_id AND sc.year = sub.year AND sc.semester=sub.semester
				WHERE ts.teacher_id=?
				GROUP BY sub.subject_id, sub.subject_name, m.major_id, m.major_name,sub.credits, sub.year,sub.semester
				ORDER BY sub.year, sub.semester, sub.subject_name
				""";
		
		try(Connection conn = DatabaseConnection.getConnection();
				PreparedStatement ps = conn.prepareCall(sql)
				){
			ps.setInt(1, teacherId);
			ResultSet rs = ps.executeQuery();
			while(rs.next()){
				list.add(new TeacherSubject(
						rs.getInt("subject_id"),
						rs.getString("subject_name"),
						rs.getString("major_name"),
	                    rs.getInt("credits"),
	                    rs.getInt("year"),
	                    rs.getInt("semester"),
	                    rs.getInt("total_students"),
	                    rs.getInt("graded_students")
						));
			}
		}
		return list;
	}


	public static void updateTeacherContact(int teacherId, String phone, String email) throws SQLException {
        String sql = "UPDATE teachers SET phone = ?, email = ? WHERE teacher_id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, phone);
            ps.setString(2, email);
            ps.setInt(3, teacherId);
            ps.executeUpdate();
        }
    }


	public static void saveOrUpdateScore(String studentId, int subjectId, int teacherId,
            int year, int semester, double att, double quiz,
            double assign, double finalExam) throws SQLException {
		double total = Math.round((att + quiz + assign + finalExam) * 100.0) / 100.0;
		String grade = (total >= 85.0) ? "A" : (total >= 80.0) ? "B+" : (total >= 70.0) ? "B" :
		               (total >= 65.0) ? "C+" : (total >= 60.0) ? "C" : (total >= 50.0) ? "D" : "F";
		String result = (total >= 50.0) ? "PASS" : "FAIL";

		String sql = """
			INSERT INTO scores (student_id, subject_id, teacher_id, year, semester,
			   attendance, quiz, assignment, final_exam, total_score, letter_grade, result)
			VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
			ON CONFLICT (student_id, subject_id, year, semester)
			DO UPDATE SET attendance = EXCLUDED.attendance,
			   quiz = EXCLUDED.quiz,
			   assignment = EXCLUDED.assignment,
			   final_exam = EXCLUDED.final_exam,
			   total_score = EXCLUDED.total_score,
			   letter_grade = EXCLUDED.letter_grade,
			   result = EXCLUDED.result
		""";

		String syncSemesterSql = """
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
			WHERE sc.student_id = ? AND sc.year = ? AND sc.semester = ?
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

		try (Connection conn = DatabaseConnection.getConnection()) {
			conn.setAutoCommit(false);
			try (PreparedStatement ps = conn.prepareStatement(sql);
			     PreparedStatement psSem = conn.prepareStatement(syncSemesterSql)) {

				ps.setString(1, studentId);
				ps.setInt(2, subjectId);
				ps.setInt(3, teacherId);
				ps.setInt(4, year);
				ps.setInt(5, semester);
				ps.setDouble(6, att);
				ps.setDouble(7, quiz);
				ps.setDouble(8, assign);
				ps.setDouble(9, finalExam);
				ps.setDouble(10, total);
				ps.setString(11, grade);
				ps.setString(12, result);
				ps.executeUpdate();

				psSem.setString(1, studentId);
				psSem.setInt(2, year);
				psSem.setInt(3, semester);
				psSem.executeUpdate();

				conn.commit();
			} catch (SQLException e) {
				conn.rollback();
				throw e;
			} finally {
				conn.setAutoCommit(true);
			}
		}
	}



	public static List<Score> getClassScores(int subjectId, String majorName, int year, int semester) throws SQLException {
		List<Score> list = new ArrayList<>();
		String sql = """
			SELECT st.student_id, st.full_name,
			       COALESCE(sc.score_id, 0) AS score_id,
			       COALESCE(sc.attendance, 0) AS attendance,
			       COALESCE(sc.quiz, 0) AS quiz,
			       COALESCE(sc.assignment, 0) AS assignment,
			       COALESCE(sc.final_exam, 0) AS final_exam,
			       COALESCE(sc.total_score, 0) AS total_score,
			       COALESCE(sc.letter_grade, '-') AS letter_grade,
			       COALESCE(sc.result, 'PENDING') AS result
			FROM students st
			JOIN majors m ON st.major_id = m.major_id
			LEFT JOIN scores sc ON st.student_id = sc.student_id
			    AND sc.subject_id = ? AND sc.year = ? AND sc.semester = ?
			WHERE EXISTS (
			    SELECT 1 FROM subject_majors sm
			    WHERE sm.subject_id = ? AND sm.major_id = st.major_id
			) AND m.major_name = ? AND st.current_year = ? AND st.current_semester = ?
			ORDER BY st.student_id
		""";

		try (Connection conn = DatabaseConnection.getConnection();
		     PreparedStatement ps = conn.prepareStatement(sql)) {
			ps.setInt(1, subjectId);
			ps.setInt(2, year);
			ps.setInt(3, semester);
			ps.setInt(4, subjectId);
			ps.setString(5, majorName);
			ps.setInt(6, year);
			ps.setInt(7, semester);

			ResultSet rs = ps.executeQuery();
			while (rs.next()) {
				Score s = new Score();
				s.setScoreId(rs.getInt("score_id"));
				s.setStudentId(rs.getString("student_id"));
				s.setStudentName(rs.getString("full_name"));
				s.setSubjectId(subjectId);
				s.setYear(year);
				s.setSemester(semester);
				s.setAttendance(rs.getDouble("attendance"));
				s.setQuiz(rs.getDouble("quiz"));
				s.setAssignment(rs.getDouble("assignment"));
				s.setFinalExam(rs.getDouble("final_exam"));
				s.setTotalScore(rs.getDouble("total_score"));
				s.setLetterGrade(rs.getString("letter_grade"));
				s.setResult(rs.getString("result"));
				list.add(s);
			}
		}
		return list;
	}

	
	public boolean changePassword(int userId, String currentPassword, String newPassword) throws SQLException {
	    String checkSql = "SELECT password_hash FROM users WHERE user_id = ?";
	    String updateSql = "UPDATE users SET password_hash = ? WHERE user_id = ?";

	    try (Connection conn = DatabaseConnection.getConnection()) {
	        // 1. Verify current password (handles both BCrypt and legacy plain-text)
	        try (PreparedStatement ps = conn.prepareStatement(checkSql)) {
	            ps.setInt(1, userId);
	            try (ResultSet rs = ps.executeQuery()) {
	                if (!rs.next()) return false;
	                String storedPassword = rs.getString("password_hash");
	                boolean matches = storedPassword != null &&
	                        (storedPassword.startsWith("$2")
	                                ? BCrypt.checkpw(currentPassword, storedPassword)
	                                : storedPassword.equals(currentPassword));
	                if (!matches) {
	                    return false;
	                }
	            }
	        }

	        // 2. Hash the new password with BCrypt and update PostgreSQL
	        String newHashed = BCrypt.hashpw(newPassword, BCrypt.gensalt());
	        try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
	            ps.setString(1, newHashed);
	            ps.setInt(2, userId);
	            return ps.executeUpdate() > 0;
	        }
	    }
	}

}

