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
                     "sc.assignment, sc.semester_score, sc.final_exam, sc.total_score, sc.letter_grade, sc.result " +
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
                     "sc.assignment, sc.semester_score, sc.final_exam, sc.total_score, sc.letter_grade, sc.result " +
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
        validateComponent(score.getAttendance(), "Attendance");
        validateComponent(score.getQuiz(), "Quiz");
        validateComponent(score.getAssignment(), "Assignment");
        validateComponent(score.getSemesterScore(), "Semester score");
        validateComponent(score.getFinalExam(), "Final exam");
        double total = Math.round(Grade.calculateWeightedTotal(score.getAttendance(), score.getQuiz(),
                score.getAssignment(), score.getSemesterScore(), score.getFinalExam()) * 100.0) / 100.0;
        String letterGrade = Grade.calculateLetterGrade(total);
        String result = Grade.calculateResult(total);
        score.setTotalScore(total);
        score.setLetterGrade(letterGrade);
        score.setResult(result);

        String sql = "INSERT INTO scores (student_id, subject_id, teacher_id, year, semester, " +
                     "attendance, quiz, assignment, semester_score, final_exam, total_score, letter_grade, result) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) " +
                     "ON CONFLICT (student_id, subject_id, year, semester) DO UPDATE SET " +
                     "teacher_id = EXCLUDED.teacher_id, " +
                     "attendance = EXCLUDED.attendance, " +
                     "quiz = EXCLUDED.quiz, " +
                     "assignment = EXCLUDED.assignment, " +
                     "semester_score = EXCLUDED.semester_score, " +
                     "final_exam = EXCLUDED.final_exam, " +
                     "total_score = EXCLUDED.total_score, " +
                     "letter_grade = EXCLUDED.letter_grade, " +
                     "result = EXCLUDED.result";

        try (Connection conn = DatabaseConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setString(1, score.getStudentId());
            pstmt.setInt(2, score.getSubjectId());
            pstmt.setInt(3, score.getTeacherId());
            pstmt.setInt(4, score.getYear());
            pstmt.setInt(5, score.getSemester());
            pstmt.setDouble(6, score.getAttendance());
            pstmt.setDouble(7, score.getQuiz());
            pstmt.setDouble(8, score.getAssignment());
            pstmt.setDouble(9, score.getSemesterScore());
            pstmt.setDouble(10, score.getFinalExam());
            pstmt.setDouble(11, total);
            pstmt.setString(12, letterGrade);
            pstmt.setString(13, result);

                boolean saved = pstmt.executeUpdate() > 0;
                if (saved) refreshSemesterResult(conn, score.getStudentId(), score.getYear(), score.getSemester());
                conn.commit();
                return saved;
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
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
        score.setSemesterScore(rs.getDouble("semester_score"));
        score.setFinalExam(rs.getDouble("final_exam"));
        score.setTotalScore(rs.getDouble("total_score"));
        score.setLetterGrade(rs.getString("letter_grade"));
        score.setResult(rs.getString("result"));
        return score;
    }

    private void validateComponent(double value,String name) {
        if(!Double.isFinite(value)||value<0||value>100)throw new IllegalArgumentException(name+" must be from 0 to 100.");
    }

    public int getTeacherIdByUserId(int userId) throws SQLException {
        String sql = "SELECT teacher_id FROM teachers WHERE user_id = ?";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, userId);
            try (ResultSet r = p.executeQuery()) { return r.next() ? r.getInt(1) : -1; }
        }
    }

    public List<TeachingSubject> getAssignedSubjects(int teacherId) throws SQLException {
        List<TeachingSubject> subjects = new ArrayList<>();
        String sql = "SELECT s.subject_id,s.subject_name,sm.major_id,m.major_name," +
                "s.credits,s.year,s.semester FROM teacher_subjects ts JOIN subjects s ON s.subject_id=ts.subject_id " +
                "JOIN subject_majors sm ON sm.subject_id=s.subject_id JOIN majors m ON m.major_id=sm.major_id " +
                "WHERE ts.teacher_id=? ORDER BY s.year,s.semester,s.subject_name,m.major_name";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, teacherId);
            try (ResultSet r = p.executeQuery()) {
                while (r.next()) subjects.add(new TeachingSubject(r.getInt("subject_id"),r.getString("subject_name"),
                        r.getInt("major_id"),r.getString("major_name"),r.getInt("credits"),r.getInt("year"),r.getInt("semester")));
            }
        }
        return subjects;
    }

    public List<TeacherScoreRecord> getClassScores(TeachingSubject subject) throws SQLException {
        List<TeacherScoreRecord> rows = new ArrayList<>();
        String sql = "SELECT st.student_id,st.full_name,sc.attendance,sc.quiz,sc.assignment,sc.semester_score," +
                "sc.final_exam,sc.total_score,sc.letter_grade,sc.result,sc.score_id " +
                "FROM students st LEFT JOIN scores sc ON sc.student_id=st.student_id AND sc.subject_id=? AND sc.year=? AND sc.semester=? " +
                "WHERE st.major_id=? AND st.current_year=? AND st.current_semester=? ORDER BY st.full_name";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1,subject.getSubjectId());p.setInt(2,subject.getYear());p.setInt(3,subject.getSemester());
            p.setInt(4,subject.getMajorId());p.setInt(5,subject.getYear());p.setInt(6,subject.getSemester());
            try(ResultSet r=p.executeQuery()) {
                while(r.next()) {
                    boolean graded=r.getObject("score_id")!=null;
                    rows.add(new TeacherScoreRecord(r.getString("student_id"),r.getString("full_name"),
                            graded?r.getDouble("attendance"):null,graded?r.getDouble("quiz"):null,
                            graded?r.getDouble("assignment"):null,graded?r.getDouble("semester_score"):null,
                            graded?r.getDouble("final_exam"):null,graded?r.getDouble("total_score"):null,
                            r.getString("letter_grade"),r.getString("result"),graded));
                }
            }
        }
        return rows;
    }

    private void refreshSemesterResult(Connection conn,String studentId,int year,int semester) throws SQLException {
        int majorId;
        try(PreparedStatement p=conn.prepareStatement("SELECT major_id FROM students WHERE student_id=?")) {
            p.setString(1,studentId);try(ResultSet r=p.executeQuery()){if(!r.next())return;majorId=r.getInt(1);}
        }
        int expected;
        try(PreparedStatement p=conn.prepareStatement("SELECT COUNT(*) FROM subject_majors sm JOIN subjects s ON s.subject_id=sm.subject_id WHERE sm.major_id=? AND s.year=? AND s.semester=?")) {
            p.setInt(1,majorId);p.setInt(2,year);p.setInt(3,semester);try(ResultSet r=p.executeQuery()){r.next();expected=r.getInt(1);}
        }
        int scored=0;int failures=0;double creditSum=0,weightedAverage=0,weightedGpa=0;
        String q="SELECT sc.total_score,sc.letter_grade,sc.result,s.credits FROM scores sc JOIN subjects s ON s.subject_id=sc.subject_id JOIN subject_majors sm ON sm.subject_id=s.subject_id WHERE sc.student_id=? AND sc.year=? AND sc.semester=? AND sm.major_id=?";
        try(PreparedStatement p=conn.prepareStatement(q)) {
            p.setString(1,studentId);p.setInt(2,year);p.setInt(3,semester);p.setInt(4,majorId);
            try(ResultSet r=p.executeQuery()){while(r.next()){scored++;int cr=Math.max(1,r.getInt("credits"));creditSum+=cr;weightedAverage+=r.getDouble("total_score")*cr;weightedGpa+=Grade.gradePoint(r.getString("letter_grade"))*cr;if(!"PASS".equalsIgnoreCase(r.getString("result")))failures++;}}
        }
        String status=expected==0||scored<expected?"IN_PROGRESS":failures==0?"PASSED":"FAILED";
        Double avg=creditSum==0?null:weightedAverage/creditSum;Double gpa=creditSum==0?null:weightedGpa/creditSum;
        String upsert="INSERT INTO semester_results(student_id,year,semester,semester_avg,gpa,promotion_status) VALUES(?,?,?,?,?,?) " +
                "ON CONFLICT(student_id,year,semester) DO UPDATE SET semester_avg=EXCLUDED.semester_avg,gpa=EXCLUDED.gpa,promotion_status=EXCLUDED.promotion_status";
        try(PreparedStatement p=conn.prepareStatement(upsert)){p.setString(1,studentId);p.setInt(2,year);p.setInt(3,semester);if(avg==null)p.setNull(4,java.sql.Types.DOUBLE);else p.setDouble(4,avg);if(gpa==null)p.setNull(5,java.sql.Types.DOUBLE);else p.setDouble(5,gpa);p.setString(6,status);p.executeUpdate();}
    }

    public static class TeachingSubject {
        private final int subjectId,majorId,credits,year,semester;private final String subjectName,majorName;
        public TeachingSubject(int id,String name,int mid,String mn,int cr,int y,int sem){subjectId=id;subjectName=name;majorId=mid;majorName=mn;credits=cr;year=y;semester=sem;}
        public int getSubjectId(){return subjectId;}public int getMajorId(){return majorId;}public int getCredits(){return credits;}public int getYear(){return year;}public int getSemester(){return semester;}public String getSubjectName(){return subjectName;}public String getMajorName(){return majorName;}
        @Override public String toString(){return subjectName+" — "+majorName+" — Year "+year+", Semester "+semester;}
    }
    public static class TeacherScoreRecord {
        private final String studentId,studentName,letterGrade,result;private final Double attendance,quiz,assignment,semesterScore,finalExam,total;private final boolean graded;
        public TeacherScoreRecord(String id,String name,Double a,Double q,Double as,Double sem,Double f,Double t,String grade,String result,boolean graded){studentId=id;studentName=name;attendance=a;quiz=q;assignment=as;semesterScore=sem;finalExam=f;total=t;letterGrade=grade;this.result=result;this.graded=graded;}
        public String getStudentId(){return studentId;}public String getStudentName(){return studentName;}public Double getAttendance(){return attendance;}public Double getQuiz(){return quiz;}public Double getAssignment(){return assignment;}public Double getSemesterScore(){return semesterScore;}public Double getFinalExam(){return finalExam;}public Double getTotal(){return total;}public String getLetterGrade(){return letterGrade;}public String getResult(){return result;}public boolean isGraded(){return graded;}
    }
}
