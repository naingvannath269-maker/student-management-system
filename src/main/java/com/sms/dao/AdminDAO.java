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

/** Database operations used by the administrator workspace. */
public class AdminDAO {
    private static final String STUDENT_SELECT = "SELECT s.student_id,s.user_id,s.major_id,COALESCE(m.major_name,'Unassigned') major_name," +
            "s.full_name,s.date_of_birth,s.gender,s.phone,s.email,s.current_year,s.current_semester " +
            "FROM students s LEFT JOIN majors m ON m.major_id=s.major_id ";

    public DashboardSummary getDashboardSummary() throws SQLException {
        String sql = "SELECT (SELECT COUNT(*) FROM students) students, (SELECT COUNT(*) FROM teachers) teachers, " +
                "(SELECT COUNT(*) FROM subjects) subjects, " +
                "(SELECT COUNT(DISTINCT student_id) FROM semester_results WHERE UPPER(promotion_status)='PASSED') ready";
        try (Connection c=DatabaseConnection.getConnection(); PreparedStatement p=c.prepareStatement(sql); ResultSet r=p.executeQuery()) {
            r.next(); return new DashboardSummary(r.getInt("students"),r.getInt("teachers"),r.getInt("subjects"),r.getInt("ready"));
        }
    }

    public List<MajorSummary> getDepartmentBreakdown() throws SQLException {
        List<MajorSummary> rows=new ArrayList<>();
        String sql="SELECT m.major_id,m.major_name,COUNT(s.student_id) student_count FROM majors m LEFT JOIN students s ON s.major_id=m.major_id GROUP BY m.major_id,m.major_name ORDER BY m.major_name";
        try(Connection c=DatabaseConnection.getConnection();PreparedStatement p=c.prepareStatement(sql);ResultSet r=p.executeQuery()) {
            while(r.next()) rows.add(new MajorSummary(r.getInt("major_id"),r.getString("major_name"),r.getInt("student_count")));
        }
        return rows;
    }

    /** user_id is a monotonically increasing account key and serves as an enrollment recency proxy. */
    public List<Student> getRecentStudents(int limit) throws SQLException {
        List<Student> rows=new ArrayList<>();
        try(Connection c=DatabaseConnection.getConnection();PreparedStatement p=c.prepareStatement(STUDENT_SELECT+"ORDER BY s.user_id DESC LIMIT ?")) {
            p.setInt(1,Math.max(1,limit)); try(ResultSet r=p.executeQuery()){while(r.next()) rows.add(mapStudent(r));}
        }
        return rows;
    }

    public List<MajorRecord> getMajors() throws SQLException {
        List<MajorRecord> rows=new ArrayList<>();
        try(Connection c=DatabaseConnection.getConnection();PreparedStatement p=c.prepareStatement("SELECT major_id,major_name FROM majors ORDER BY major_name");ResultSet r=p.executeQuery()) {
            while(r.next()) rows.add(new MajorRecord(r.getInt(1),r.getString(2)));
        }
        return rows;
    }
    public void addMajor(String name) throws SQLException { execute("INSERT INTO majors(major_name) VALUES(?)",name.trim()); }
    public void updateMajor(int id,String name) throws SQLException {
        try(Connection c=DatabaseConnection.getConnection();PreparedStatement p=c.prepareStatement("UPDATE majors SET major_name=? WHERE major_id=?")) {p.setString(1,name.trim());p.setInt(2,id);p.executeUpdate();}
    }
    public void deleteMajor(int id) throws SQLException { try(Connection c=DatabaseConnection.getConnection();PreparedStatement p=c.prepareStatement("DELETE FROM majors WHERE major_id=?")){p.setInt(1,id);p.executeUpdate();} }

    public List<Student> getStudents(String search,Integer majorId,Integer year,Integer semester) throws SQLException {
        StringBuilder sql=new StringBuilder(STUDENT_SELECT).append("WHERE 1=1 ");
        if(search!=null&&!search.isBlank()) sql.append("AND (LOWER(s.student_id) LIKE ? OR LOWER(s.full_name) LIKE ?) ");
        if(majorId!=null) sql.append("AND s.major_id=? "); if(year!=null) sql.append("AND s.current_year=? "); if(semester!=null) sql.append("AND s.current_semester=? ");
        sql.append("ORDER BY s.student_id");
        List<Student> rows=new ArrayList<>();
        try(Connection c=DatabaseConnection.getConnection();PreparedStatement p=c.prepareStatement(sql.toString())) {
            int i=1; if(search!=null&&!search.isBlank()){String q="%"+search.trim().toLowerCase()+"%";p.setString(i++,q);p.setString(i++,q);}
            if(majorId!=null)p.setInt(i++,majorId); if(year!=null)p.setInt(i++,year); if(semester!=null)p.setInt(i,semester);
            try(ResultSet r=p.executeQuery()){while(r.next())rows.add(mapStudent(r));}
        }
        return rows;
    }

    /** Student login name is always the student ID. Account and profile creation are atomic. */
    public void addStudent(Student s,String password) throws SQLException {
        String userSql="INSERT INTO users(username,password_hash,role) VALUES(?,?,'student') RETURNING user_id";
        String sql="INSERT INTO students(student_id,user_id,major_id,full_name,date_of_birth,gender,phone,email,current_year,current_semester) VALUES(?,?,?,?,?,?,?,?,?,?)";
        inTransaction(c->{int uid=insertUser(c,userSql,s.getStudentId(),password);try(PreparedStatement p=c.prepareStatement(sql)){bindStudent(p,s,uid);p.executeUpdate();}return null;});
    }
    public void updateStudent(Student s,String newPassword) throws SQLException {
        String sql="UPDATE students SET major_id=?,full_name=?,date_of_birth=?,gender=?,phone=?,email=?,current_year=?,current_semester=? WHERE student_id=?";
        inTransaction(c->{try(PreparedStatement p=c.prepareStatement(sql)){p.setInt(1,s.getMajorId());p.setString(2,s.getFullName());p.setDate(3,s.getDateOfBirth()==null?null:Date.valueOf(s.getDateOfBirth()));p.setString(4,s.getGender());p.setString(5,s.getPhone());p.setString(6,s.getEmail());p.setInt(7,s.getCurrentYear());p.setInt(8,s.getCurrentSemester());p.setString(9,s.getStudentId());p.executeUpdate();}
            if(newPassword!=null&&!newPassword.isBlank())updatePassword(c,s.getUserId(),newPassword);return null;});
    }
    public void deleteStudent(String id) throws SQLException {try(Connection c=DatabaseConnection.getConnection();PreparedStatement p=c.prepareStatement("DELETE FROM users WHERE user_id=(SELECT user_id FROM students WHERE student_id=?) AND role='student'")){p.setString(1,id);p.executeUpdate();}}

    public List<TeacherRecord> getTeachers() throws SQLException {
        List<TeacherRecord> rows=new ArrayList<>();
        String sql="SELECT t.teacher_id,t.user_id,u.username,t.full_name,t.phone,t.email,COUNT(ts.subject_id) assigned_count FROM teachers t JOIN users u ON u.user_id=t.user_id LEFT JOIN teacher_subjects ts ON ts.teacher_id=t.teacher_id GROUP BY t.teacher_id,t.user_id,u.username,t.full_name,t.phone,t.email ORDER BY t.full_name";
        try(Connection c=DatabaseConnection.getConnection();PreparedStatement p=c.prepareStatement(sql);ResultSet r=p.executeQuery()) {while(r.next())rows.add(new TeacherRecord(r.getInt("teacher_id"),r.getInt("user_id"),r.getString("username"),r.getString("full_name"),r.getString("phone"),r.getString("email"),r.getInt("assigned_count")));}
        return rows;
    }
    public void addTeacher(TeacherRecord t,String password) throws SQLException {
        inTransaction(c->{int uid=insertUser(c,"INSERT INTO users(username,password_hash,role) VALUES(?,?,'teacher') RETURNING user_id",t.getUsername(),password);
            try(PreparedStatement p=c.prepareStatement("INSERT INTO teachers(user_id,full_name,phone,email) VALUES(?,?,?,?)")){p.setInt(1,uid);p.setString(2,t.getFullName());p.setString(3,t.getPhone());p.setString(4,t.getEmail());p.executeUpdate();}return null;});
    }
    public void updateTeacher(TeacherRecord t,String newPassword) throws SQLException {
        inTransaction(c->{try(PreparedStatement p=c.prepareStatement("UPDATE teachers SET full_name=?,phone=?,email=? WHERE teacher_id=?")){p.setString(1,t.getFullName());p.setString(2,t.getPhone());p.setString(3,t.getEmail());p.setInt(4,t.getTeacherId());p.executeUpdate();}
            try(PreparedStatement p=c.prepareStatement("UPDATE users SET username=? WHERE user_id=? AND role='teacher'")){p.setString(1,t.getUsername());p.setInt(2,t.getUserId());p.executeUpdate();}
            if(newPassword!=null&&!newPassword.isBlank())updatePassword(c,t.getUserId(),newPassword);return null;});
    }
    public void deleteTeacher(int userId) throws SQLException {try(Connection c=DatabaseConnection.getConnection();PreparedStatement p=c.prepareStatement("DELETE FROM users WHERE user_id=? AND role='teacher'")){p.setInt(1,userId);p.executeUpdate();}}

    public List<CourseAssignmentRecord> getAssignments() throws SQLException {
        List<CourseAssignmentRecord> rows=new ArrayList<>();
        String sql="SELECT t.teacher_id,t.full_name,s.subject_id,s.subject_name,m.major_name,s.credits,s.year,s.semester FROM teacher_subjects ts JOIN teachers t ON t.teacher_id=ts.teacher_id JOIN subjects s ON s.subject_id=ts.subject_id LEFT JOIN majors m ON m.major_id=s.major_id ORDER BY t.full_name,s.subject_name";
        try(Connection c=DatabaseConnection.getConnection();PreparedStatement p=c.prepareStatement(sql);ResultSet r=p.executeQuery()){while(r.next())rows.add(new CourseAssignmentRecord(r.getInt("teacher_id"),r.getString("full_name"),r.getInt("subject_id"),r.getString("subject_name"),r.getString("major_name"),r.getInt("credits"),r.getInt("year"),r.getInt("semester")));}
        return rows;
    }
    public void assignSubject(int teacherId,int subjectId) throws SQLException {try(Connection c=DatabaseConnection.getConnection();PreparedStatement p=c.prepareStatement("INSERT INTO teacher_subjects(teacher_id,subject_id) VALUES(?,?) ON CONFLICT DO NOTHING")){p.setInt(1,teacherId);p.setInt(2,subjectId);p.executeUpdate();}}
    public void updateSubjectAssignment(int oldTeacherId,int oldSubjectId,int newTeacherId,int newSubjectId) throws SQLException {
        inTransaction(c->{
            try(PreparedStatement p=c.prepareStatement("UPDATE teacher_subjects SET teacher_id=?,subject_id=? WHERE teacher_id=? AND subject_id=?")){
                p.setInt(1,newTeacherId);p.setInt(2,newSubjectId);p.setInt(3,oldTeacherId);p.setInt(4,oldSubjectId);
                if(p.executeUpdate()==0)throw new SQLException("The selected assignment no longer exists. Refresh and try again.");
            }
            return null;
        });
    }
    public void unassignSubject(int teacherId,int subjectId) throws SQLException {try(Connection c=DatabaseConnection.getConnection();PreparedStatement p=c.prepareStatement("DELETE FROM teacher_subjects WHERE teacher_id=? AND subject_id=?")){p.setInt(1,teacherId);p.setInt(2,subjectId);p.executeUpdate();}}

    public List<SubjectRecord> getSubjects(Integer majorId,Integer year) throws SQLException {
        List<SubjectRecord> rows=new ArrayList<>();StringBuilder sql=new StringBuilder("SELECT s.subject_id,s.subject_name,s.major_id,COALESCE(m.major_name,'Unassigned') major_name,s.credits,s.year,s.semester FROM subjects s LEFT JOIN majors m ON m.major_id=s.major_id WHERE 1=1 ");
        if(majorId!=null)sql.append("AND s.major_id=? ");if(year!=null)sql.append("AND s.year=? ");sql.append("ORDER BY major_name,s.year,s.semester,s.subject_name");
        try(Connection c=DatabaseConnection.getConnection();PreparedStatement p=c.prepareStatement(sql.toString())){int i=1;if(majorId!=null)p.setInt(i++,majorId);if(year!=null)p.setInt(i,year);try(ResultSet r=p.executeQuery()){while(r.next())rows.add(new SubjectRecord(r.getInt("subject_id"),r.getString("subject_name"),r.getInt("major_id"),r.getString("major_name"),r.getInt("credits"),r.getInt("year"),r.getInt("semester")));}}
        return rows;
    }
    public void addSubject(SubjectRecord s) throws SQLException {String sql="INSERT INTO subjects(major_id,subject_name,credits,year,semester) VALUES(?,?,?,?,?)";try(Connection c=DatabaseConnection.getConnection();PreparedStatement p=c.prepareStatement(sql)){bindSubject(p,s);p.executeUpdate();}}
    public void updateSubject(SubjectRecord s) throws SQLException {String sql="UPDATE subjects SET major_id=?,subject_name=?,credits=?,year=?,semester=? WHERE subject_id=?";try(Connection c=DatabaseConnection.getConnection();PreparedStatement p=c.prepareStatement(sql)){bindSubject(p,s);p.setInt(6,s.getSubjectId());p.executeUpdate();}}
    public void deleteSubject(int id) throws SQLException {try(Connection c=DatabaseConnection.getConnection();PreparedStatement p=c.prepareStatement("DELETE FROM subjects WHERE subject_id=?")){p.setInt(1,id);p.executeUpdate();}}

    public List<StandingRecord> getStandings(int year,int semester,String status) throws SQLException {
        List<StandingRecord> rows=new ArrayList<>();StringBuilder sql=new StringBuilder("SELECT s.student_id,s.full_name,COALESCE(m.major_name,'Unassigned') major_name,s.current_year,s.current_semester,sr.semester_avg,sr.gpa,COALESCE(UPPER(sr.promotion_status),'IN_PROGRESS') status,s.user_id FROM students s LEFT JOIN majors m ON m.major_id=s.major_id LEFT JOIN semester_results sr ON sr.student_id=s.student_id AND sr.year=? AND sr.semester=? WHERE ((s.current_year=? AND s.current_semester=?) OR sr.result_id IS NOT NULL) ");
        if(status!=null&&!status.equalsIgnoreCase("ALL"))sql.append("AND UPPER(COALESCE(sr.promotion_status,'IN_PROGRESS'))=? ");sql.append("ORDER BY s.student_id");
        try(Connection c=DatabaseConnection.getConnection();PreparedStatement p=c.prepareStatement(sql.toString())){p.setInt(1,year);p.setInt(2,semester);p.setInt(3,year);p.setInt(4,semester);if(status!=null&&!status.equalsIgnoreCase("ALL"))p.setString(5,status.toUpperCase());try(ResultSet r=p.executeQuery()){while(r.next())rows.add(new StandingRecord(r.getString("student_id"),r.getString("full_name"),r.getString("major_name"),r.getInt("current_year"),r.getInt("current_semester"),r.getObject("semester_avg")==null?null:r.getDouble("semester_avg"),r.getObject("gpa")==null?null:r.getDouble("gpa"),r.getString("status"),r.getInt("user_id")));}}
        return rows;
    }
    public int promotePassed(int year,int semester) throws SQLException {
        return inTransaction(c->{List<String> ids=new ArrayList<>();String q="SELECT s.student_id FROM students s JOIN semester_results sr ON sr.student_id=s.student_id AND sr.year=? AND sr.semester=? WHERE s.current_year=? AND s.current_semester=? AND UPPER(sr.promotion_status)='PASSED' FOR UPDATE";
            try(PreparedStatement p=c.prepareStatement(q)){p.setInt(1,year);p.setInt(2,semester);p.setInt(3,year);p.setInt(4,semester);try(ResultSet r=p.executeQuery()){while(r.next())ids.add(r.getString(1));}}
            for(String id:ids)promoteOne(c,id,year,semester);return ids.size();});
    }
    public void promoteOne(String id,int year,int semester) throws SQLException {inTransaction(c->{promoteOne(c,id,year,semester);return null;});}
    private void promoteOne(Connection c,String id,int year,int semester) throws SQLException {
        String status=(year==4&&semester==2)?"GRADUATED":"PROMOTED";
        if(!(year==4&&semester==2)){int nextYear=semester==1?year:year+1;int nextSem=semester==1?2:1;try(PreparedStatement p=c.prepareStatement("UPDATE students SET current_year=?,current_semester=? WHERE student_id=? AND current_year=? AND current_semester=?")){p.setInt(1,nextYear);p.setInt(2,nextSem);p.setString(3,id);p.setInt(4,year);p.setInt(5,semester);p.executeUpdate();}}
        try(PreparedStatement p=c.prepareStatement("UPDATE semester_results SET promotion_status=? WHERE student_id=? AND year=? AND semester=?")){p.setString(1,status);p.setString(2,id);p.setInt(3,year);p.setInt(4,semester);p.executeUpdate();}
    }
    public void keepForRepeat(String id,int year,int semester) throws SQLException {
        inTransaction(c->{try(PreparedStatement p=c.prepareStatement("UPDATE students SET current_year=?,current_semester=? WHERE student_id=?")){p.setInt(1,year);p.setInt(2,semester);p.setString(3,id);p.executeUpdate();}
            try(PreparedStatement p=c.prepareStatement("INSERT INTO semester_results(student_id,year,semester,promotion_status) VALUES(?,?,?,'FAILED') ON CONFLICT(student_id,year,semester) DO UPDATE SET promotion_status='FAILED'")){p.setString(1,id);p.setInt(2,year);p.setInt(3,semester);p.executeUpdate();}return null;});
    }

    private void execute(String sql,String value)throws SQLException{try(Connection c=DatabaseConnection.getConnection();PreparedStatement p=c.prepareStatement(sql)){p.setString(1,value);p.executeUpdate();}}
    private int insertUser(Connection c,String sql,String username,String password)throws SQLException{try(PreparedStatement p=c.prepareStatement(sql)){p.setString(1,username.trim());p.setString(2,BCrypt.hashpw(password,BCrypt.gensalt()));try(ResultSet r=p.executeQuery()){r.next();return r.getInt(1);}}}
    private void updatePassword(Connection c,int userId,String password)throws SQLException{try(PreparedStatement p=c.prepareStatement("UPDATE users SET password_hash=? WHERE user_id=?")){p.setString(1,BCrypt.hashpw(password,BCrypt.gensalt()));p.setInt(2,userId);p.executeUpdate();}}
    private void bindStudent(PreparedStatement p,Student s,int uid)throws SQLException{p.setString(1,s.getStudentId());p.setInt(2,uid);p.setInt(3,s.getMajorId());p.setString(4,s.getFullName());p.setDate(5,s.getDateOfBirth()==null?null:Date.valueOf(s.getDateOfBirth()));p.setString(6,s.getGender());p.setString(7,s.getPhone());p.setString(8,s.getEmail());p.setInt(9,s.getCurrentYear());p.setInt(10,s.getCurrentSemester());}
    private void bindSubject(PreparedStatement p,SubjectRecord s)throws SQLException{p.setInt(1,s.getMajorId());p.setString(2,s.getSubjectName());p.setInt(3,s.getCredits());p.setInt(4,s.getYear());p.setInt(5,s.getSemester());}
    private Student mapStudent(ResultSet r)throws SQLException{Date d=r.getDate("date_of_birth");return new Student(r.getString("student_id"),r.getInt("user_id"),r.getInt("major_id"),r.getString("major_name"),r.getString("full_name"),d==null?null:d.toLocalDate(),r.getString("gender"),r.getString("phone"),r.getString("email"),r.getInt("current_year"),r.getInt("current_semester"));}
    @FunctionalInterface private interface SqlWork<T>{T run(Connection c)throws SQLException;}
    private <T>T inTransaction(SqlWork<T> work)throws SQLException{try(Connection c=DatabaseConnection.getConnection()){c.setAutoCommit(false);try{T value=work.run(c);c.commit();return value;}catch(SQLException|RuntimeException e){c.rollback();throw e;}}}

    public static class DashboardSummary {private final int students,teachers,subjects,ready;public DashboardSummary(int s,int t,int c,int r){students=s;teachers=t;subjects=c;ready=r;}public int getStudents(){return students;}public int getTeachers(){return teachers;}public int getSubjects(){return subjects;}public int getReady(){return ready;}}
    public static class MajorSummary {private final int majorId,studentCount;private final String majorName;public MajorSummary(int id,String name,int count){majorId=id;majorName=name;studentCount=count;}public int getMajorId(){return majorId;}public String getMajorName(){return majorName;}public int getStudentCount(){return studentCount;}}
    public static class MajorRecord {private final int majorId;private final String majorName;public MajorRecord(int id,String name){majorId=id;majorName=name;}public int getMajorId(){return majorId;}public String getMajorName(){return majorName;}@Override public String toString(){return majorName;}}
    public static class TeacherRecord {private final int teacherId,userId,assignedCount;private final String username,fullName,phone,email;public TeacherRecord(int tid,int uid,String u,String n,String p,String e,int count){teacherId=tid;userId=uid;username=u;fullName=n;phone=p;email=e;assignedCount=count;}public int getTeacherId(){return teacherId;}public int getUserId(){return userId;}public String getUsername(){return username;}public String getFullName(){return fullName;}public String getPhone(){return phone;}public String getEmail(){return email;}public int getAssignedCount(){return assignedCount;}@Override public String toString(){return fullName+" ("+username+")";}}
    public static class SubjectRecord {private final int subjectId,majorId,credits,year,semester;private final String subjectName,majorName;public SubjectRecord(int id,String name,int mid,String mn,int cr,int y,int sem){subjectId=id;subjectName=name;majorId=mid;majorName=mn;credits=cr;year=y;semester=sem;}public int getSubjectId(){return subjectId;}public String getSubjectName(){return subjectName;}public int getMajorId(){return majorId;}public String getMajorName(){return majorName;}public int getCredits(){return credits;}public int getYear(){return year;}public int getSemester(){return semester;}@Override public String toString(){return subjectName+" (Y"+year+" S"+semester+")";}}
    public static class CourseAssignmentRecord {private final int teacherId,subjectId,credits,year,semester;private final String teacherName,subjectName,majorName;public CourseAssignmentRecord(int ti,String tn,int si,String sn,String mn,int cr,int y,int se){teacherId=ti;teacherName=tn;subjectId=si;subjectName=sn;majorName=mn;credits=cr;year=y;semester=se;}public int getTeacherId(){return teacherId;}public int getSubjectId(){return subjectId;}public int getCredits(){return credits;}public int getYear(){return year;}public int getSemester(){return semester;}public String getTeacherName(){return teacherName;}public String getSubjectName(){return subjectName;}public String getMajorName(){return majorName;}}
    public static class StandingRecord {private final String studentId,fullName,majorName,status;private final int year,semester,userId;private final Double average,gpa;public StandingRecord(String id,String name,String major,int y,int s,Double a,Double g,String st,int uid){studentId=id;fullName=name;majorName=major;year=y;semester=s;average=a;gpa=g;status=st;userId=uid;}public String getStudentId(){return studentId;}public String getFullName(){return fullName;}public String getMajorName(){return majorName;}public int getYear(){return year;}public int getSemester(){return semester;}public Double getAverage(){return average;}public Double getGpa(){return gpa;}public String getStatus(){return status;}public int getUserId(){return userId;}}
}
