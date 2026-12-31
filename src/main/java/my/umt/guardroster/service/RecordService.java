package my.umt.guardroster.service;

import my.umt.guardroster.dao.ReferenceDao;
import my.umt.guardroster.dao.RosterDao;
import my.umt.guardroster.db.Database;
import my.umt.guardroster.model.Models.Approval;
import my.umt.guardroster.model.Models.Assignment;
import my.umt.guardroster.model.Models.Checkpoint;
import my.umt.guardroster.model.Models.Week;
import my.umt.guardroster.util.PdfExporter;
import my.umt.guardroster.util.Web;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

/** UC-06: record search, read-only record view and PDF/CSV export for Published and Archived weeks. */
public final class RecordService {

    private RecordService() {
    }

    public static List<Week> search(String status, String from, String to) throws ServiceException {
        LocalDate f = Web.dateOrNull(from);
        LocalDate t = Web.dateOrNull(to);
        if (!from.trim().isEmpty() && f == null) throw new ServiceException("Start date must be a valid date.");
        if (!to.trim().isEmpty() && t == null) throw new ServiceException("End date must be a valid date.");
        if (f != null && t != null && f.isAfter(t)) throw new ServiceException("Start date must not be after the end date.");
        Database.archiveEndedWeeks();
        List<Week> list = RosterDao.listWeeksForRecord(status, f == null ? null : f.toString(), t == null ? null : t.toString());
        int required = requiredSlots();
        for (Week w : list) {
            w.requiredSlots = required;
            w.coveredSlots = Math.min(w.assignmentCount, required);
            w.unfilledSlots = Math.max(0, required - w.coveredSlots);
            w.extraShifts = Math.max(0, w.assignmentCount - required);
        }
        return list;
    }

    private static int requiredSlots() {
        int staff = 0;
        for (Checkpoint p : ReferenceDao.listCheckpoints()) {
            if (p.active) staff += p.requiredStaff;
        }
        return staff * 3 * 7;
    }

    public static Week getRecord(int weekId) throws ServiceException {
        Week w = RosterDao.findWeekById(weekId);
        if (w == null || (!"Published".equals(w.status) && !"Archived".equals(w.status))) {
            throw new ServiceException("Only Published or Archived weeks can be opened as records.");
        }
        return w;
    }

    public static byte[] exportPdf(int weekId) throws ServiceException {
        Week w = getRecord(weekId);
        Approval ap = RosterDao.getApproval(weekId);
        List<Assignment> list = RosterDao.getAssignments(weekId);
        return PdfExporter.rosterPdf(w, ap, list);
    }

    public static byte[] exportCsv(int weekId) throws ServiceException {
        Week w = getRecord(weekId);
        List<Assignment> list = RosterDao.getAssignments(weekId);
        StringBuilder b = new StringBuilder();
        b.append("Roster Record,").append(csv(w.startDate)).append(",").append(csv(w.endDate)).append(",")
                .append(csv(w.status)).append("\r\n");
        b.append("Date,Day,Shift,Shift Name,Start,End,Post,Post Type,Guard,Staff No,Source\r\n");
        for (Assignment a : list) {
            b.append(csv(a.dutyDate)).append(',')
                    .append(csv(Web.dayName(a.dutyDate))).append(',')
                    .append(csv(a.shiftCode)).append(',')
                    .append(csv(a.shiftName)).append(',')
                    .append(csv(a.startTime)).append(',')
                    .append(csv(a.endTime)).append(',')
                    .append(csv(a.postName)).append(',')
                    .append(csv(a.postType)).append(',')
                    .append(csv(a.guardName)).append(',')
                    .append(csv(a.staffNo)).append(',')
                    .append(csv(a.source)).append("\r\n");
        }
        return ("\uFEFF" + b).getBytes(StandardCharsets.UTF_8);
    }

    private static String csv(String s) {
        if (s == null) return "";
        if (s.contains(",") || s.contains("\"") || s.contains("\n") || s.contains("\r")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }
}
