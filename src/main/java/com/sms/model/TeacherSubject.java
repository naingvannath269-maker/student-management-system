package com.sms.model;

public class TeacherSubject {
	private final int subjectId;
	private final String subjectName;
	private final String majorName;
	private final int credits;
	private final int year;
	private final int semester;
	private final int totalStudents;
	private final int gradedStudents;
	
	public TeacherSubject(int subjectId, String subjectName, String majorName, int credits, int year,int semester, int totalStudents, int gradedStudents ) {
		this.subjectId=subjectId;
		this.subjectName= subjectName;
		this.majorName= majorName;
		this.credits = credits;
		this.year = year;
		this.semester= semester;
		this.totalStudents = totalStudents;
		this.gradedStudents = gradedStudents;
	}
	
	public int getSubjectId() { return subjectId; }
    public String getSubjectName() { return subjectName; }
    public String getMajorName() { return majorName; }
    public int getCredits() { return credits; }
    public int getYear() { return year; }
    public int getSemester() { return semester; }
    public int getTotalStudents() { return totalStudents; }
    public int getGradedStudents() { return gradedStudents; }
    public String getGradedRatio() { return gradedStudents + " / " + totalStudents; }
    
    @Override
    public String toString() {
        return subjectName;
    }
}
