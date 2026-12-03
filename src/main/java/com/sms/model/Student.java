package com.sms.model;

import java.time.LocalDate;

public class Student extends Person {
    private String studentId;
    private int majorId;
    private String majorName;
    private int currentYear;
    private int currentSemester;

    public Student() {
    }

    public Student(String studentId, int userId, int majorId, String majorName,
                   String fullName, LocalDate dateOfBirth, String gender,
                   String phone, String email, int currentYear, int currentSemester) {
        super(userId, fullName, dateOfBirth, gender, phone, email);
        this.studentId = studentId;
        this.majorId = majorId;
        this.majorName = majorName;
        this.currentYear = currentYear;
        this.currentSemester = currentSemester;
    }

    public String getStudentId() {
        return studentId;
    }

    public void setStudentId(String studentId) {
        this.studentId = studentId;
    }

    public int getMajorId() {
        return majorId;
    }

    public void setMajorId(int majorId) {
        this.majorId = majorId;
    }

    public String getMajorName() {
        return majorName;
    }

    public void setMajorName(String majorName) {
        this.majorName = majorName;
    }

    public int getCurrentYear() {
        return currentYear;
    }

    public void setCurrentYear(int currentYear) {
        this.currentYear = currentYear;
    }

    public int getCurrentSemester() {
        return currentSemester;
    }

    public void setCurrentSemester(int currentSemester) {
        this.currentSemester = currentSemester;
    }
}
