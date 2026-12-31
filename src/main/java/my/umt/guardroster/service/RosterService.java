package my.umt.guardroster.service;

import my.umt.guardroster.dao.ReferenceDao;
import my.umt.guardroster.dao.RosterDao;
import my.umt.guardroster.dao.UserGuardDao;
import my.umt.guardroster.db.Database;
import my.umt.guardroster.model.Models.*;
import my.umt.guardroster.util.Web;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** UC-04: weekly roster preparation, generation, manual edits, approval, publishing and the active rule. */
public final class RosterService {

    private RosterService() {
    }

    public static Week prepareWeek(String date, int adminId) throws ServiceException {
        if (!Web.isMonday(date)) {
            throw new ServiceException("Week start date must be a Monday. Choose a Monday date.");
        }
        Week existing = RosterDao.findWeekByStart(date);
        if (existing != null) return existing;
        Rule rule = ReferenceDao.getActiveRule();
        if (rule == null) throw new ServiceException("No active scheduling rule exists. Save a rule first.");
        try {
            int id = RosterDao.createWeek(date, rule.ruleId, adminId);
            return RosterDao.findWeekById(id);
        } catch (SQLException e) {
            throw new ServiceException("Could not prepare the week: " + e.getMessage());
        }
    }

    public static void saveRule(Rule form, int adminId) throws ServiceException {
        form.ruleName = Web.trim(form.ruleName);
        if (form.ruleName.isEmpty()) throw new ServiceException("Rule name is required.");
        if (form.targetShifts < 1 || form.targetShifts > 7) throw new ServiceException("Target shifts per guard must be between 1 and 7.");
        if (form.maxShifts < 5 || form.maxShifts > 7) throw new ServiceException("Maximum shifts per guard must be between 5 and 7.");
        if (form.targetShifts > form.maxShifts) throw new ServiceException("Target shifts cannot be greater than maximum shifts.");
        if (form.targetPerShiftType < 1 || form.targetPerShiftType > 3) throw new ServiceException("Target per shift type must be between 1 and 3.");
        if (form.targetRestDays < 0 || form.targetRestDays > 2) throw new ServiceException("Target rest days must be between 0 and 2.");
        if (form.maxSamePost < 1 || form.maxSamePost > 7) throw new ServiceException("Maximum same post per week must be between 1 and 7.");
        Rule current = ReferenceDao.getActiveRule();
        int ruleId = current == null ? form.ruleId : current.ruleId;
        if (ReferenceDao.ruleNameExists(form.ruleName, ruleId)) throw new ServiceException("Rule name already exists.");
        try {
            ReferenceDao.updateRule(ruleId, form.ruleName, form.targetShifts, form.maxShifts, form.targetPerShiftType,
                    form.targetRestDays, form.maxSamePost, adminId);
        } catch (SQLException e) {
            throw new ServiceException("Could not save rule: " + e.getMessage());
        }
    }

    public static void generateWeek(int weekId) throws ServiceException {
        Week week = RosterDao.findWeekById(weekId);
        if (week == null) throw new ServiceException("Roster week was not found.");
        if (!week.isDraft()) throw new ServiceException("This week is " + week.getStatus() + " and is locked. Only a Draft week can be generated.");
        Rule rule = ReferenceDao.getActiveRule();
        List<Guard> guards = new ArrayList<Guard>();
        for (Guard g : UserGuardDao.listGuards(null, "Active")) {
            if ("Active".equals(g.employmentStatus) && "Active".equals(g.accountStatus)) guards.add(g);
        }
        List<Checkpoint> posts = new ArrayList<Checkpoint>();
        for (Checkpoint p : ReferenceDao.listCheckpoints()) {
            if (p.active) posts.add(p);
        }
        List<Shift> shifts = ReferenceDao.listShifts();
        if (rule == null) throw new ServiceException("No active scheduling rule exists. Save a rule first.");
        if (guards.isEmpty()) throw new ServiceException("No active security guard exists. Add or activate a guard first.");
        if (posts.isEmpty()) throw new ServiceException("No active post exists. Add or activate a post first.");
        if (shifts.isEmpty()) throw new ServiceException("No shift records exist.");
        Map<Integer, Set<String>> leaveDays = UserGuardDao.leaveDaysInWeek(week.startDate);
        List<Assignment> generated = RosterGenerationEngine.generate(week, rule, guards, leaveDays, posts, shifts);
        try {
            RosterDao.replaceAssignments(weekId, generated);
        } catch (SQLException e) {
            throw new ServiceException("Generation failed and the previous saved draft was kept unchanged: " + e.getMessage());
        }
    }

    public static RosterSummary summary(Week week) {
        RosterSummary s = new RosterSummary();
        s.week = week;
        if (week == null) {
            s.canApprove = false;
            return s;
        }
        Rule rule = ReferenceDao.findRuleById(week.ruleId);
        if (rule == null) rule = ReferenceDao.getActiveRule();
        s.rule = rule;
        List<Assignment> assignments = RosterDao.getAssignments(week.weekId);
        s.assignments = assignments;
        s.assignmentCount = assignments.size();

        List<Checkpoint> allPosts = ReferenceDao.listCheckpoints();
        Map<Integer, Checkpoint> postById = new HashMap<Integer, Checkpoint>();
        List<Checkpoint> activePosts = new ArrayList<Checkpoint>();
        for (Checkpoint p : allPosts) {
            postById.put(p.checkpointId, p);
            if (p.active) activePosts.add(p);
        }
        List<Shift> shifts = ReferenceDao.listShifts();
        List<Guard> guards = UserGuardDao.listGuards(null, null);
        Map<Integer, Guard> guardById = new HashMap<Integer, Guard>();
        int activeGuards = 0;
        for (Guard g : guards) {
            guardById.put(g.guardId, g);
            if ("Active".equals(g.employmentStatus) && "Active".equals(g.accountStatus)) activeGuards++;
        }
        s.activeGuards = activeGuards;

        Map<String, List<Assignment>> byCell = new HashMap<String, List<Assignment>>();
        Map<String, Integer> counts = new HashMap<String, Integer>();
        for (Assignment a : assignments) {
            String cell = a.dutyDate + "|" + a.shiftCode;
            List<Assignment> list = byCell.get(cell);
            if (list == null) {
                list = new ArrayList<Assignment>();
                byCell.put(cell, list);
            }
            list.add(a);
            String key = cell + "|" + a.checkpointId;
            Integer n = counts.get(key);
            counts.put(key, n == null ? 1 : n + 1);
        }

        LocalDate start = LocalDate.parse(week.startDate);
        int requiredTotal = 0;
        int coveredTotal = 0;
        int unfilledTotal = 0;
        // Review the requirement per active post, shift and day. Posts deactivated after generation do not satisfy coverage.
        for (int d = 0; d < 7; d++) {
            String date = start.plusDays(d).toString();
            for (Shift shift : shifts) {
                String cell = date + "|" + shift.code;
                int cellReq = 0;
                int cellCov = 0;
                for (Checkpoint post : activePosts) {
                    String key = cell + "|" + post.checkpointId;
                    int have = counts.containsKey(key) ? counts.get(key) : 0;
                    int need = post.requiredStaff;
                    cellReq += need;
                    int cov = Math.min(have, need);
                    cellCov += cov;
                    int gap = Math.max(0, need - have);
                    if (gap > 0 && week.isDraft()) {
                        s.approvalIssues.add(date + " " + Web.shortDay(date) + " " + shift.name + " - " + post.name
                                + ": " + have + "/" + need + " staff (need " + gap + " more).");
                    }
                }
                requiredTotal += cellReq;
                coveredTotal += cellCov;
                unfilledTotal += Math.max(0, cellReq - cellCov);

                DayCell dc = new DayCell();
                dc.date = date;
                dc.dayName = Web.dayName(date);
                dc.shiftCode = shift.code;
                dc.required = cellReq;
                dc.covered = cellCov;
                dc.full = cellReq > 0 && cellCov >= cellReq;
                dc.statusClass = dc.full ? "full" : (cellCov == 0 ? "empty" : "partial");
                List<Assignment> cellList = byCell.get(cell);
                if (cellList != null) dc.assignments = cellList;
                s.cells.add(dc);
            }
        }
        s.requiredSlots = requiredTotal;
        s.coveredSlots = coveredTotal;
        s.unfilledSlots = unfilledTotal;

        if (week.isDraft()) {
            Map<Integer, Set<String>> leaveDays = UserGuardDao.leaveDaysInWeek(week.startDate);
            for (Assignment a : assignments) {
                Guard g = guardById.get(a.guardId);
                Checkpoint p = postById.get(a.checkpointId);
                if (g == null || !"Active".equals(g.employmentStatus) || !"Active".equals(g.accountStatus)) {
                    s.approvalIssues.add(a.dutyDate + " " + a.shiftCode + " - guard " + a.staffNo + " is not active.");
                }
                if (p == null || !p.active) {
                    s.approvalIssues.add(a.dutyDate + " " + a.shiftCode + " - post " + a.postName + " is not active.");
                }
                Set<String> leave = leaveDays.get(a.guardId);
                if (g != null && leave != null && leave.contains(a.dutyDate)) {
                    s.approvalIssues.add(a.dutyDate + " " + a.shiftCode + " - guard " + a.staffNo + " is on approved leave.");
                }
            }
        }

        // Fairness snapshot for active guards plus any guard with assignments in a locked week.
        Map<Integer, GuardFairness> fairness = new LinkedHashMap<Integer, GuardFairness>();
        for (Guard g : guards) {
            if (!"Active".equals(g.employmentStatus) || !"Active".equals(g.accountStatus)) continue;
            GuardFairness gf = new GuardFairness();
            gf.guardId = g.guardId;
            gf.staffNo = g.staffNo;
            gf.fullName = g.fullName;
            fairness.put(g.guardId, gf);
        }
        Map<Integer, Map<Integer, Integer>> postCounts = new HashMap<Integer, Map<Integer, Integer>>();
        for (Assignment a : assignments) {
            GuardFairness gf = fairness.get(a.guardId);
            if (gf == null) continue;
            gf.totalShifts++;
            if ("A".equals(a.shiftCode)) gf.shiftsA++;
            else if ("B".equals(a.shiftCode)) gf.shiftsB++;
            else if ("C".equals(a.shiftCode)) gf.shiftsC++;
            Map<Integer, Integer> pc = postCounts.get(a.guardId);
            if (pc == null) {
                pc = new HashMap<Integer, Integer>();
                postCounts.put(a.guardId, pc);
            }
            Integer n = pc.get(a.checkpointId);
            pc.put(a.checkpointId, n == null ? 1 : n + 1);
        }
        int extraTotal = 0;
        int onMax = 0;
        int target = rule == null ? 6 : rule.targetShifts;
        int max = rule == null ? 7 : rule.maxShifts;
        for (GuardFairness gf : fairness.values()) {
            Map<Integer, Integer> pc = postCounts.get(gf.guardId);
            int repeated = 0;
            if (pc != null) {
                for (Integer n : pc.values()) if (n != null && n > 1) repeated += (n - 1);
            }
            gf.repeatedPosts = repeated;
            gf.extraShifts = Math.max(0, gf.totalShifts - target);
            extraTotal += gf.extraShifts;
            if (gf.totalShifts >= max) onMax++;
            if (gf.totalShifts == 0) {
                gf.status = "No shifts";
                gf.displayClass = "under";
            } else if (gf.totalShifts > target) {
                gf.status = gf.extraShifts + " extra";
                gf.displayClass = "over";
            } else if (gf.totalShifts < target) {
                gf.status = "Below target";
                gf.displayClass = "under";
            } else {
                gf.status = "On target";
                gf.displayClass = "ok";
            }
        }
        s.fairness = new ArrayList<GuardFairness>(fairness.values());
        s.extraShifts = extraTotal;
        s.guardsOnMax = onMax;
        s.canApprove = week.isDraft() && s.approvalIssues.isEmpty() && s.requiredSlots > 0;

        // keep week summary fields in sync for list pages
        week.requiredSlots = requiredTotal;
        week.coveredSlots = coveredTotal;
        week.unfilledSlots = unfilledTotal;
        week.extraShifts = extraTotal;
        week.assignmentCount = assignments.size();
        return s;
    }

    public static String editAssignment(int assignmentId, int guardId, int checkpointId) throws ServiceException {
        Assignment a = RosterDao.findAssignment(assignmentId);
        if (a == null) throw new ServiceException("Assignment was not found.");
        Week week = RosterDao.findWeekById(a.weekId);
        if (week == null || !week.isDraft()) throw new ServiceException("Only a Draft week can be edited. This week is locked.");
        Guard g = UserGuardDao.findGuard(guardId);
        if (g == null || !"Active".equals(g.employmentStatus) || !"Active".equals(g.accountStatus)) {
            throw new ServiceException("The replacement guard must be an active security guard.");
        }
        if (UserGuardDao.leaveOverlaps(guardId, a.dutyDate, a.dutyDate, null)) {
            throw new ServiceException("The selected guard is on approved leave on " + a.dutyDate + ".");
        }
        if (RosterDao.assignmentExists(guardId, a.dutyDate, a.shiftId, assignmentId)) {
            throw new ServiceException("The selected guard is already assigned to that date and shift.");
        }
        Checkpoint p = ReferenceDao.findCheckpoint(checkpointId);
        if (p == null || !p.active) throw new ServiceException("The duty post must be active.");
        try {
            RosterDao.updateAssignment(assignmentId, guardId, checkpointId);
        } catch (SQLException e) {
            throw new ServiceException("Could not save assignment: " + e.getMessage());
        }
        RosterSummary s = summary(RosterDao.findWeekById(a.weekId));
        if (s.unfilledSlots > 0) {
            return "Assignment saved with a coverage warning: " + s.unfilledSlots
                    + " slot(s) are uncovered. Approval is blocked until the gap is fixed.";
        }
        return "Assignment saved.";
    }

    public static String deleteAssignment(int assignmentId) throws ServiceException {
        Assignment a = RosterDao.findAssignment(assignmentId);
        if (a == null) throw new ServiceException("Assignment was not found.");
        Week week = RosterDao.findWeekById(a.weekId);
        if (week == null || !week.isDraft()) throw new ServiceException("Only a Draft week can be edited. This week is locked.");
        try {
            RosterDao.deleteAssignment(assignmentId);
        } catch (SQLException e) {
            throw new ServiceException("Could not remove assignment: " + e.getMessage());
        }
        RosterSummary s = summary(week);
        if (s.unfilledSlots > 0) return "Assignment removed with a coverage warning: " + s.unfilledSlots + " slot(s) are uncovered.";
        return "Assignment removed.";
    }

    public static void addAssignment(int weekId, int guardId, int shiftId, int checkpointId, String dutyDate) throws ServiceException {
        Week week = RosterDao.findWeekById(weekId);
        if (week == null) throw new ServiceException("Roster week was not found.");
        if (!week.isDraft()) throw new ServiceException("Only a Draft week can be edited. This week is locked.");
        LocalDate d = Web.dateOrNull(dutyDate);
        LocalDate start = LocalDate.parse(week.startDate);
        if (d == null || d.isBefore(start) || d.isAfter(start.plusDays(6))) {
            throw new ServiceException("Duty date must be inside the selected week.");
        }
        Guard g = UserGuardDao.findGuard(guardId);
        if (g == null || !"Active".equals(g.employmentStatus) || !"Active".equals(g.accountStatus)) {
            throw new ServiceException("The guard must be an active security guard.");
        }
        if (UserGuardDao.leaveOverlaps(guardId, dutyDate, dutyDate, null)) {
            throw new ServiceException("The selected guard is on approved leave on " + dutyDate + ".");
        }
        Checkpoint p = ReferenceDao.findCheckpoint(checkpointId);
        if (p == null || !p.active) throw new ServiceException("The duty post must be active.");
        if (ReferenceDao.findShift(shiftId) == null) throw new ServiceException("Shift was not found.");
        if (RosterDao.assignmentExists(guardId, dutyDate, shiftId, null)) {
            throw new ServiceException("The selected guard is already assigned to that date and shift.");
        }
        try {
            RosterDao.insertManualAssignment(weekId, guardId, shiftId, checkpointId, d.toString());
        } catch (SQLException e) {
            throw new ServiceException("Could not add assignment: " + e.getMessage());
        }
    }

    public static void approveWeek(int weekId, int adminId, String remarks) throws ServiceException {
        Week week = RosterDao.findWeekById(weekId);
        if (week == null) throw new ServiceException("Roster week was not found.");
        if (!week.isDraft()) throw new ServiceException("Only a Draft week can be approved.");
        RosterSummary s = summary(week);
        if (!s.approvalIssues.isEmpty()) {
            StringBuilder b = new StringBuilder("Approval blocked: ");
            int shown = Math.min(3, s.approvalIssues.size());
            for (int i = 0; i < shown; i++) {
                if (i > 0) b.append(" ");
                b.append(s.approvalIssues.get(i));
            }
            if (s.approvalIssues.size() > shown) b.append(" ... and ").append(s.approvalIssues.size() - shown).append(" more issue(s).");
            throw new ServiceException(b.toString());
        }
        try {
            RosterDao.approveWeek(weekId, adminId, remarks == null ? null : remarks.trim());
        } catch (SQLException e) {
            throw new ServiceException("Approval failed: " + e.getMessage());
        }
    }

    public static void publishWeek(int weekId) throws ServiceException {
        Week week = RosterDao.findWeekById(weekId);
        if (week == null) throw new ServiceException("Roster week was not found.");
        if (!week.isApproved()) {
            throw new ServiceException("Only an Approved roster can be published. Approve the roster first.");
        }
        try {
            RosterDao.publishWeek(weekId);
        } catch (SQLException e) {
            throw new ServiceException("Publishing failed: " + e.getMessage());
        }
    }

    public static ScheduleView guardSchedule(int guardId, String requestedWeek) {
        ScheduleView view = new ScheduleView();
        view.publishedWeeks = RosterDao.listPublishedWeeks();
        LocalDate current = LocalDate.now(Database.MYT);
        String weekStart = Web.isMonday(requestedWeek) ? requestedWeek : Web.mondayOf(current);
        view.requestedWeek = weekStart;
        view.prevWeek = LocalDate.parse(weekStart).minusWeeks(1).toString();
        view.nextWeek = LocalDate.parse(weekStart).plusWeeks(1).toString();
        Week week = RosterDao.findWeekByStart(weekStart);
        if (week != null && "Published".equals(week.status)) {
            view.week = week;
            List<Assignment> list = RosterDao.getAssignments(week.weekId, guardId);
            Map<String, ScheduleDay> days = new LinkedHashMap<String, ScheduleDay>();
            LocalDate start = LocalDate.parse(week.startDate);
            for (int i = 0; i < 7; i++) {
                LocalDate d = start.plusDays(i);
                ScheduleDay sd = new ScheduleDay();
                sd.date = d.toString();
                sd.dayName = Web.dayName(sd.date);
                days.put(sd.date, sd);
            }
            for (Assignment a : list) {
                ScheduleDay sd = days.get(a.dutyDate);
                if (sd != null) sd.shifts.add(a);
                view.shiftCount++;
            }
            view.days = new ArrayList<ScheduleDay>(days.values());
            for (ScheduleDay sd : view.days) if (sd.shifts.isEmpty()) view.restDays++;
        }
        return view;
    }

    public static String detectLeaveConflictMessage(int guardId, String start, String end) {
        List<String> conflicts = UserGuardDao.draftConflicts(guardId, start, end);
        if (conflicts.isEmpty()) return null;
        return "Leave saved. " + conflicts.size() + " existing draft assignment(s) conflict with these dates ("
                + conflicts.get(0) + (conflicts.size() > 1 ? "; ..." : "") + "). Regenerate the draft in Roster Planning.";
    }
}
