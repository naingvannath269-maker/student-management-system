package com.sms.dao;

import com.sms.config.DatabaseConnection;
import com.sms.model.Grade;
import com.sms.model.Score;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ScoreDAO {

    public List<Score> getScoresByStudentId(String studentId) {
        List<Score> scores = new ArrayList<>();
        String sql = "SELECT sc.score_id, sc.student_id, sc.subject_id, sb.subject_name, sb.credits, " +
                     "sc.teacher_id, sc.year, sc.semester, sc.attendance, sc.quiz, " +
                     "sc.assignment, sc.final_exam, sc.total_score, sc.letter_grade, sc.result " +
                     "FROM scores sc " +
                     "JOIN subjects sb ON sc.subject_id = sb.subject_id " +
                     "WHERE sc.student_id = ? " +
                     "ORDER BY sc.year, sc.semester, sb.subject_name";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, studentId);
            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    scores.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return scores;
    }

    public List<Score> getScoresByStudentAndTerm(String studentId, int year, int semester) {
        List<Score> scores = new ArrayList<>();
        String sql = "SELECT sc.score_id, sc.student_id, sc.subject_id, sb.subject_name, sb.credits, " +
                     "sc.teacher_id, sc.year, sc.semester, sc.attendance, sc.quiz, " +
                     "sc.assignment, sc.final_exam, sc.total_score, sc.letter_grade, sc.result " +
                     "FROM scores sc " +
                     "JOIN subjects sb ON sc.subject_id = sb.subject_id " +
                     "WHERE sc.student_id = ? AND sc.year = ? AND sc.semester = ? " +
                     "ORDER BY sb.subject_name";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, studentId);
            pstmt.setInt(2, year);
            pstmt.setInt(3, semester);

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    scores.add(mapRow(rs));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return scores;
    }

    public boolean saveOrUpdateScore(Score score) {
        double total = score.getTotalScore() > 0
                ? score.getTotalScore()
                : score.getAttendance() + score.getQuiz() + score.getAssignment() + score.getFinalExam();

        String letterGrade = (score.getLetterGrade() != null && !score.getLetterGrade().isBlank())
                ? score.getLetterGrade()
                : Grade.calculateLetterGrade(total);

        String result = (score.getResult() != null && !score.getResult().isBlank())
                ? score.getResult()
                : Grade.calculateResult(total);

        String sql = "INSERT INTO scores (student_id, subject_id, teacher_id, year, semester, " +
                     "attendance, quiz, assignment, final_exam, total_score, letter_grade, result) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) " +
                     "ON CONFLICT (student_id, subject_id, year, semester) DO UPDATE SET " +
                     "teacher_id = EXCLUDED.teacher_id, " +
                     "attendance = EXCLUDED.attendance, " +
                     "quiz = EXCLUDED.quiz, " +
                     "assignment = EXCLUDED.assignment, " +
                     "final_exam = EXCLUDED.final_exam, " +
                     "total_score = EXCLUDED.total_score, " +
                     "letter_grade = EXCLUDED.letter_grade, " +
                     "result = EXCLUDED.result";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, score.getStudentId());
            pstmt.setInt(2, score.getSubjectId());
            pstmt.setInt(3, score.getTeacherId());
            pstmt.setInt(4, score.getYear());
            pstmt.setInt(5, score.getSemester());
            pstmt.setDouble(6, score.getAttendance());
            pstmt.setDouble(7, score.getQuiz());
            pstmt.setDouble(8, score.getAssignment());
            pstmt.setDouble(9, score.getFinalExam());
            pstmt.setDouble(10, total);
            pstmt.setString(11, letterGrade);
            pstmt.setString(12, result);

            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    private Score mapRow(ResultSet rs) throws SQLException {
        Score score = new Score();
        score.setScoreId(rs.getInt("score_id"));
        score.setStudentId(rs.getString("student_id"));
        score.setSubjectId(rs.getInt("subject_id"));
        score.setSubjectName(rs.getString("subject_name"));
        score.setCredits(rs.getInt("credits"));
        score.setTeacherId(rs.getInt("teacher_id"));
        score.setYear(rs.getInt("year"));
        score.setSemester(rs.getInt("semester"));
        score.setAttendance(rs.getDouble("attendance"));
        score.setQuiz(rs.getDouble("quiz"));
        score.setAssignment(rs.getDouble("assignment"));
        score.setFinalExam(rs.getDouble("final_exam"));
        score.setTotalScore(rs.getDouble("total_score"));
        score.setLetterGrade(rs.getString("letter_grade"));
        score.setResult(rs.getString("result"));
        return score;
    }
}
