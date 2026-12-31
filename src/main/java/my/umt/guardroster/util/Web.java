package my.umt.guardroster.util;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.Locale;

/** Small request/formatting helpers shared by controllers and JSP views. */
public final class Web {

    public static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);

    private Web() {
    }

    public static String esc(Object value) {
        if (value == null) {
            return "";
        }
        String s = value.toString();
        StringBuilder b = new StringBuilder(s.length() + 16);
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            switch (ch) {
                case '&': b.append("&amp;"); break;
                case '<': b.append("&lt;"); break;
                case '>': b.append("&gt;"); break;
                case '"': b.append("&quot;"); break;
                case '\'': b.append("&#39;"); break;
                default: b.append(ch);
            }
        }
        return b.toString();
    }

    public static String trim(String value) {
        return value == null ? "" : value.trim();
    }

    public static int intParam(String value, int fallback) {
        try {
            return Integer.parseInt(trim(value));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    public static Integer intOrNull(String value) {
        try {
            String t = trim(value);
            return t.isEmpty() ? null : Integer.valueOf(t);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static LocalDate dateOrNull(String value) {
        try {
            return LocalDate.parse(trim(value));
        } catch (Exception e) {
            return null;
        }
    }

    public static String prettyDate(String iso) {
        LocalDate d = dateOrNull(iso);
        return d == null ? "" : d.format(DATE_FMT);
    }

    public static String dayName(String iso) {
        LocalDate d = dateOrNull(iso);
        return d == null ? "" : d.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.ENGLISH);
    }

    public static String shortDay(String iso) {
        LocalDate d = dateOrNull(iso);
        return d == null ? "" : d.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH);
    }

    public static String mondayOf(LocalDate date) {
        return date.with(DayOfWeek.MONDAY).toString();
    }

    public static boolean isMonday(String iso) {
        LocalDate d = dateOrNull(iso);
        return d != null && d.getDayOfWeek() == DayOfWeek.MONDAY;
    }

    public static String badgeClass(String status) {
        if ("Active".equals(status)) return "pill green";
        if ("Inactive".equals(status)) return "pill grey";
        if ("Draft".equals(status)) return "pill blue";
        if ("Approved".equals(status)) return "pill amber";
        if ("Published".equals(status)) return "pill green";
        if ("Archived".equals(status)) return "pill grey";
        if ("Administrator".equals(status)) return "pill dark";
        if ("Security Guard".equals(status)) return "pill teal";
        return "pill";
    }
}
