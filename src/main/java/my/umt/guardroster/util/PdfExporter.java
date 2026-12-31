package my.umt.guardroster.util;

import my.umt.guardroster.model.Models.Assignment;
import my.umt.guardroster.model.Models.Approval;
import my.umt.guardroster.model.Models.Week;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Dependency-free PDF writer for roster record exports. Produces a compact A4 table
 * with the week header, approval details and every assignment row.
 */
public final class PdfExporter {

    private PdfExporter() {
    }

    public static byte[] rosterPdf(Week week, Approval approval, List<Assignment> assignments) {
        List<String> lines = new ArrayList<String>();
        lines.add("AI-Assisted Security Guard Roster Scheduling System");
        lines.add("Roster record: " + week.getStartDate() + " to " + week.getEndDate());
        lines.add("Status: " + week.getStatus() + " | Rule: " + nullSafe(week.getRuleName())
                + " | Assignments: " + assignments.size());
        if (approval != null) {
            lines.add("Approved by: " + nullSafe(approval.getApprovedBy()) + " at " + nullSafe(approval.getDecisionAt()));
            if (approval.getRemarks() != null && !approval.getRemarks().trim().isEmpty()) {
                lines.add("Remarks: " + approval.getRemarks());
            }
        }
        lines.add("");
        lines.add(String.format("%-10s %-6s %-18s %-22s %-16s %-10s", "Date", "Shift", "Time", "Duty Post", "Guard", "Source"));
        lines.add("----------------------------------------------------------------------------------------------------");
        for (Assignment a : assignments) {
            lines.add(String.format("%-10s %-6s %-18s %-22s %-16s %-10s",
                    a.getDutyDate(),
                    a.getShiftCode(),
                    a.getStartTime() + "-" + a.getEndTime(),
                    trunc(a.getPostName(), 22),
                    trunc(a.getStaffNo() + " " + a.getGuardName(), 16),
                    a.getSource()));
        }
        return writePdf(lines);
    }

    private static String nullSafe(String s) {
        return s == null ? "" : s;
    }

    private static String trunc(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max - 1) + ".";
    }

    private static String pdfEscape(String s) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (ch == '(' || ch == ')' || ch == '\\') {
                b.append('\\').append(ch);
            } else if (ch >= 32 && ch <= 126) {
                b.append(ch);
            } else {
                b.append('?');
            }
        }
        return b.toString();
    }

    private static byte[] writePdf(List<String> lines) {
        final int linesPerPage = 52;
        List<List<String>> pages = new ArrayList<List<String>>();
        for (int i = 0; i < lines.size(); i += linesPerPage) {
            pages.add(lines.subList(i, Math.min(lines.size(), i + linesPerPage)));
        }
        if (pages.isEmpty()) {
            pages.add(new ArrayList<String>());
        }

        StringBuilder out = new StringBuilder();
        List<Integer> offsets = new ArrayList<Integer>();
        out.append("%PDF-1.4\n");
        int pageCount = pages.size();
        int[] pageObjIds = new int[pageCount];
        for (int i = 0; i < pageCount; i++) {
            pageObjIds[i] = 4 + i * 2;
        }

        List<String> objects = new ArrayList<String>();
        objects.add("<< /Type /Catalog /Pages 2 0 R >>");
        objects.add("<< /Type /Pages /Kids [" + kids(pageObjIds) + "] /Count " + pageCount + " >>");
        objects.add("<< /Type /Font /Subtype /Type1 /BaseFont /Courier >>");

        for (int p = 0; p < pageCount; p++) {
            StringBuilder stream = new StringBuilder();
            stream.append("BT\n/F1 8 Tf\n40 802 Td\n10 TL\n");
            for (String line : pages.get(p)) {
                stream.append("(").append(pdfEscape(line)).append(") Tj\nT*\n");
            }
            stream.append("ET\n");
            String content = stream.toString();
            int contentObj = pageObjIds[p] + 1;
            objects.add("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 3 0 R >> >> /Contents " + contentObj + " 0 R >>");
            objects.add("<< /Length " + content.getBytes(StandardCharsets.ISO_8859_1).length + " >>\nstream\n" + content + "endstream");
        }

        for (int i = 0; i < objects.size(); i++) {
            offsets.add(out.length());
            out.append(i + 1).append(" 0 obj\n").append(objects.get(i)).append("\nendobj\n");
        }
        int xref = out.length();
        out.append("xref\n0 ").append(objects.size() + 1).append("\n");
        out.append("0000000000 65535 f \n");
        for (Integer off : offsets) {
            out.append(String.format("%010d 00000 n \n", off));
        }
        out.append("trailer\n<< /Size ").append(objects.size() + 1).append(" /Root 1 0 R >>\nstartxref\n").append(xref).append("\n%%EOF\n");
        return out.toString().getBytes(StandardCharsets.ISO_8859_1);
    }

    private static String kids(int[] ids) {
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < ids.length; i++) {
            if (i > 0) b.append(' ');
            b.append(ids[i]).append(" 0 R");
        }
        return b.toString();
    }
}
