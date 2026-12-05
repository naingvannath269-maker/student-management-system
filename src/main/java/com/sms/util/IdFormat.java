package com.sms.util;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class IdFormat {
    private static final Pattern LEGACY_STUDENT_ID = Pattern.compile("(?i)^S(\\d+)$");
    private static final Pattern FORMATTED_STUDENT_ID = Pattern.compile("(?i)^STU-(\\d+)$");

    private IdFormat() {}

    public static String student(String id) {
        if (id == null || id.isBlank()) return id == null ? "" : id;
        Matcher formatted = FORMATTED_STUDENT_ID.matcher(id.trim());
        if (formatted.matches()) return "STU-" + pad(formatted.group(1));
        Matcher legacy = LEGACY_STUDENT_ID.matcher(id.trim());
        if (legacy.matches()) return "STU-" + pad(legacy.group(1));
        return id;
    }

    public static String teacher(int id) {
        return String.format(Locale.ROOT, "TCH-%03d", id);
    }

    public static int parseTeacher(String id) {
        if (id == null) throw new IllegalArgumentException("Teacher ID is missing.");
        String normalized = id.trim().replaceFirst("(?i)^TCH-", "");
        return Integer.parseInt(normalized);
    }

    private static String pad(String digits) {
        return "0".repeat(Math.max(0, 3 - digits.length())) + digits;
    }
}
