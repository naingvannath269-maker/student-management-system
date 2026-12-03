package com.sms.model;

public class Grade {
    private String letterGrade;
    private double minScore;
    private double gpaPoints;
    private String result;

    public Grade() {
    }

    public Grade(String letterGrade, double minScore, double gpaPoints, String result) {
        this.letterGrade = letterGrade;
        this.minScore = minScore;
        this.gpaPoints = gpaPoints;
        this.result = result;
    }

    public String getLetterGrade() {
        return letterGrade;
    }

    public void setLetterGrade(String letterGrade) {
        this.letterGrade = letterGrade;
    }

    public double getMinScore() {
        return minScore;
    }

    public void setMinScore(double minScore) {
        this.minScore = minScore;
    }

    public double getGpaPoints() {
        return gpaPoints;
    }

    public void setGpaPoints(double gpaPoints) {
        this.gpaPoints = gpaPoints;
    }

    public String getResult() {
        return result;
    }

    public void setResult(String result) {
        this.result = result;
    }

    public static String calculateLetterGrade(double totalScore) {
        if (totalScore >= 85) return "A";
        if (totalScore >= 80) return "B+";
        if (totalScore >= 75) return "B";
        if (totalScore >= 70) return "C+";
        if (totalScore >= 65) return "C";
        if (totalScore >= 50) return "D";
        return "F";
    }

    public static String calculateResult(double totalScore) {
        return totalScore >= 50 ? "Passed" : "Failed";
    }

    @Override
    public String toString() {
        return letterGrade;
    }
}
