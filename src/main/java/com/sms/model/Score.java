package com.sms.model;

public class Score {
    private int scoreId;
    private String studentId;
    private int subjectId;
    private String subjectName;
    private int credits;
    private int teacherId;
    private int year;
    private int semester;
    private double attendance;
    private double quiz;
    private double assignment;
    private double semesterScore;
    private double finalExam;
    private double totalScore;
    private String letterGrade;
    private String result;
    
    private String studentName;

    public Score() {
    }

    public Score(int scoreId, String studentId, int subjectId, String subjectName,
                 int teacherId, int year, int semester, double attendance,
                 double quiz, double assignment, double finalExam,
                 double totalScore, String letterGrade, String result) {
        this.scoreId = scoreId;
        this.studentId = studentId;
        this.subjectId = subjectId;
        this.subjectName = subjectName;
        this.teacherId = teacherId;
        this.year = year;
        this.semester = semester;
        this.attendance = attendance;
        this.quiz = quiz;
        this.assignment = assignment;
        this.finalExam = finalExam;
        this.totalScore = totalScore;
        this.letterGrade = letterGrade;
        this.result = result;
    }

    public int getScoreId() {
        return scoreId;
    }

    public void setScoreId(int scoreId) {
        this.scoreId = scoreId;
    }

    public String getStudentId() {
        return studentId;
    }

    public void setStudentId(String studentId) {
        this.studentId = studentId;
    }

    public int getSubjectId() {
        return subjectId;
    }

    public void setSubjectId(int subjectId) {
        this.subjectId = subjectId;
    }

    public String getSubjectName() {
        return subjectName;
    }

    public void setSubjectName(String subjectName) {
        this.subjectName = subjectName;
    }

    public int getCredits() {
        return credits;
    }

    public void setCredits(int credits) {
        this.credits = credits;
    }

    public int getTeacherId() {
        return teacherId;
    }

    public void setTeacherId(int teacherId) {
        this.teacherId = teacherId;
    }

    public int getYear() {
        return year;
    }

    public void setYear(int year) {
        this.year = year;
    }

    public int getSemester() {
        return semester;
    }

    public void setSemester(int semester) {
        this.semester = semester;
    }

    public double getAttendance() {
        return attendance;
    }

    public void setAttendance(double attendance) {
        this.attendance = attendance;
    }

    public double getQuiz() {
        return quiz;
    }

    public void setQuiz(double quiz) {
        this.quiz = quiz;
    }

    public double getAssignment() {
        return assignment;
    }

    public void setAssignment(double assignment) {
        this.assignment = assignment;
    }

    public double getSemesterScore() { return semesterScore; }

    public void setSemesterScore(double semesterScore) { this.semesterScore = semesterScore; }

    public double getFinalExam() {
        return finalExam;
    }

    public void setFinalExam(double finalExam) {
        this.finalExam = finalExam;
    }

    public double getTotalScore() {
        return totalScore;
    }

    public void setTotalScore(double totalScore) {
        this.totalScore = totalScore;
    }

    public String getLetterGrade() {
        return letterGrade;
    }

    public void setLetterGrade(String letterGrade) {
        this.letterGrade = letterGrade;
    }

    public String getResult() {
        return result;
    }

    public void setResult(String result) {
        this.result = result;
    }
    
    public String getStudentName() {
        return studentName;
    }

    public void setStudentName(String studentName) {
        this.studentName = studentName;
    }
}
