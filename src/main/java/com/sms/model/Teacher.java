package com.sms.model;

public class Teacher extends Person{
	private int teacherId;
	
	public Teacher() {
		super();
	}
	
	public Teacher(int teacherId, int userId, String fullName, String phone, String email) {
		super(userId, fullName, null, null, phone, email);
		this.teacherId=teacherId;
	}
	
	public int getTeacherId() {
        return teacherId;
    }

    public void setTeacherId(int teacherId) {
        this.teacherId = teacherId;
    }
}
