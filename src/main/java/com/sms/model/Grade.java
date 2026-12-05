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
        if (totalScore >= 70) return "B";
        if (totalScore >= 60) return "C";
        if (totalScore >= 50) return "D";
        return "F";
    }

    public static String calculateResult(double totalScore) {
        return totalScore >= 60 ? "PASS" : "FAIL";
    }

    public static double calculateWeightedTotal(double attendance, double quiz, double assignment,
                                                double semesterScore, double finalExam) {
        return attendance * 0.10 + quiz * 0.10 + assignment * 0.20
                + semesterScore * 0.20 + finalExam * 0.40;
    }

    public static double gradePoint(String letterGrade) {
        if (letterGrade == null) return 0.0;
        return switch (letterGrade.trim().toUpperCase()) {
            case "A" -> 4.0;
            case "B+" -> 3.5;
            case "B" -> 3.0;
            case "C+", "C" -> 2.5;
            case "D+", "D" -> 2.0;
            default -> 0.0;
        };
    }

    @Override
    public String toString() {
        return letterGrade;
    }
}
