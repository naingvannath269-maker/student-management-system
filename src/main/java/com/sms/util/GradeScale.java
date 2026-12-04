package com.sms.util;

import com.sms.model.Score;

import java.util.List;


public final class GradeScale {

    private GradeScale() { }

    public static double gradePoint(String grade) {
        if (grade == null) return 0.0;
        switch (grade.trim().toUpperCase()) {
            case "A":  return 4.0;
            case "B+": return 3.5;
            case "B":  return 3.0;
            case "C+": return 2.5;
            case "C":  return 2.0;
            case "D":  return 1.5;
            case "E":  return 1.0;
            default:   return 0.0;   // F or unknown
        }
    }


    public static double gpa(List<Score> scores) {
        double credits = 0, points = 0;
        for (Score s : scores) {
            int cr = creditsOf(s);
            credits += cr;
            points += gradePoint(s.getLetterGrade()) * cr;
        }
        return credits == 0 ? 0.0 : points / credits;
    }

    public static int totalCredits(List<Score> scores) {
        int total = 0;
        for (Score s : scores) total += creditsOf(s);
        return total;
    }

    /** If a subject has no credits stored, count it as 1 so it still affects the average. */
    public static int creditsOf(Score s) {
        return s.getCredits() > 0 ? s.getCredits() : 1;
    }

    /** Rows for the legend printed on the transcript: grade, score range, remark. */
    public static String[][] legend() {
        return new String[][] {
            {"A",  "85% - 100%", "Excellent"},
            {"B+", "80% - 84%",  "Very Good"},
            {"B",  "70% - 79%",  "Good"},
            {"C+", "65% - 69%",  "Fairly Good"},
            {"C",  "50% - 64%",  "Fair"},
            {"D",  "45% - 49%",  "Poor"},
            {"E",  "40% - 44%",  "Very Poor"},
            {"F",  "39% and below", "Failure"}
        };
    }
}
