package my.umt.guardroster.web;

import my.umt.guardroster.dao.ReferenceDao;
import my.umt.guardroster.dao.RosterDao;
import my.umt.guardroster.dao.UserGuardDao;
import my.umt.guardroster.db.Database;
import my.umt.guardroster.model.Models.Checkpoint;
import my.umt.guardroster.model.Models.DayCell;
import my.umt.guardroster.model.Models.Guard;
import my.umt.guardroster.model.Models.RosterSummary;
import my.umt.guardroster.model.Models.Shift;
import my.umt.guardroster.model.Models.User;
import my.umt.guardroster.model.Models.Week;
import my.umt.guardroster.service.RosterService;
import my.umt.guardroster.service.ServiceException;
import my.umt.guardroster.util.Web;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** UI-08 Weekly Roster Planning, UI-09 Edit Assignment and UI-10 Approve Weekly Roster (FR-13 to FR-19). */
@WebServlet("/roster")
public class RosterServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User admin = requireAdmin(req, resp);
        if (admin == null) return;
        String requested = param(req, "week");
        String monday = Web.mondayOf(LocalDate.now(Database.MYT));
        if (!requested.isEmpty()) {
            if (Web.isMonday(requested)) {
                monday = requested;
            } else {
                req.setAttribute("pageError", "Week start date must be a Monday. Choose a Monday.");
            }
        }
        Week week = RosterDao.findWeekByStart(monday);
        RosterSummary summary = week == null ? null : RosterService.summary(week);
        String cellKey = param(req, "cell");
        DayCell selectedCell = null;
        Map<Integer, Integer> cellPostCounts = new HashMap<Integer, Integer>();
        List<Checkpoint> activePosts = new ArrayList<Checkpoint>();
        for (Checkpoint p : ReferenceDao.listCheckpoints()) {
            if (p.active) activePosts.add(p);
        }
        if (summary != null) {
            if (cellKey.isEmpty() && !summary.cells.isEmpty()) {
                DayCell first = summary.cells.get(0);
                cellKey = first.date + "|" + first.shiftCode;
            }
            for (DayCell dc : summary.cells) {
                if ((dc.date + "|" + dc.shiftCode).equals(cellKey)) {
                    selectedCell = dc;
                    break;
                }
            }
            if (selectedCell != null) {
                for (Checkpoint p : activePosts) cellPostCounts.put(p.checkpointId, 0);
                for (my.umt.guardroster.model.Models.Assignment a : selectedCell.assignments) {
                    Integer n = cellPostCounts.get(a.checkpointId);
                    cellPostCounts.put(a.checkpointId, n == null ? 1 : n + 1);
                }
            }
        }
        List<Guard> activeGuards = new ArrayList<Guard>();
        for (Guard g : UserGuardDao.listGuards(null, "Active")) {
            if ("Active".equals(g.employmentStatus) && "Active".equals(g.accountStatus)) activeGuards.add(g);
        }
        req.setAttribute("week", week);
        req.setAttribute("summary", summary);
        req.setAttribute("monday", monday);
        req.setAttribute("cellKey", cellKey);
        req.setAttribute("selectedCell", selectedCell);
        req.setAttribute("cellPostCounts", cellPostCounts);
        req.setAttribute("activePosts", activePosts);
        req.setAttribute("shifts", ReferenceDao.listShifts());
        req.setAttribute("activeGuards", activeGuards);
        req.setAttribute("pageTitle", "Roster Planning");
        forward(req, resp, "roster");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User admin = requireAdmin(req, resp);
        if (admin == null) return;
        if (!verifyCsrf(req)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Your session has expired. Refresh and try again.");
            return;
        }
        String action = param(req, "action");
        Integer weekId = intParam(req, "weekId");
        String weekStart = null;
        if (weekId != null) {
            Week w = RosterDao.findWeekById(weekId);
            if (w != null) weekStart = w.startDate;
        }
        String back = weekStart == null ? "/roster" : "/roster?week=" + weekStart;
        try {
            if ("prepare".equals(action)) {
                Week w = RosterService.prepareWeek(param(req, "weekDate"), admin.userId);
                flash(req, "Draft week prepared for " + w.startDate + ".");
                redirect(req, resp, "/roster?week=" + w.startDate);
                return;
            } else if ("generate".equals(action)) {
                if (weekId == null) throw new ServiceException("Prepare a week before generating a roster.");
                RosterService.generateWeek(weekId);
                RosterSummary s = RosterService.summary(RosterDao.findWeekById(weekId));
                String msg = "Draft generated: " + s.coveredSlots + "/" + s.requiredSlots + " slots covered, "
                        + s.extraShifts + " extra shift(s), " + s.unfilledSlots + " unfilled slot(s).";
                if (s.unfilledSlots > 0) flashWarning(req, msg + " Fill the gaps or edit the rule before approval.");
                else flash(req, msg);
            } else if ("editAssignment".equals(action)) {
                Integer assignmentId = intParam(req, "assignmentId");
                Integer guardId = intParam(req, "guardId");
                Integer checkpointId = intParam(req, "checkpointId");
                if (assignmentId == null || guardId == null || checkpointId == null) {
                    throw new ServiceException("Choose a replacement guard and duty post.");
                }
                String msg = RosterService.editAssignment(assignmentId, guardId, checkpointId);
                if (msg.toLowerCase().contains("warning")) flashWarning(req, msg); else flash(req, msg);
            } else if ("deleteAssignment".equals(action)) {
                Integer assignmentId = intParam(req, "assignmentId");
                if (assignmentId == null) throw new ServiceException("Assignment was not found.");
                String msg = RosterService.deleteAssignment(assignmentId);
                if (msg.toLowerCase().contains("warning")) flashWarning(req, msg); else flash(req, msg);
            } else if ("addAssignment".equals(action)) {
                if (weekId == null) throw new ServiceException("Roster week was not found.");
                Integer guardId = intParam(req, "guardId");
                Integer shiftId = intParam(req, "shiftId");
                Integer checkpointId = intParam(req, "checkpointId");
                if (guardId == null || shiftId == null || checkpointId == null) {
                    throw new ServiceException("Choose a guard, shift and duty post before adding an assignment.");
                }
                RosterService.addAssignment(weekId, guardId, shiftId, checkpointId, param(req, "dutyDate"));
                flash(req, "Manual assignment added.");
            } else if ("approve".equals(action)) {
                if (weekId == null) throw new ServiceException("Roster week was not found.");
                RosterService.approveWeek(weekId, admin.userId, param(req, "remarks"));
                flash(req, "Roster approved and locked. The approval record was saved.");
            } else if ("publish".equals(action)) {
                if (weekId == null) throw new ServiceException("Roster week was not found.");
                RosterService.publishWeek(weekId);
                flash(req, "Roster published. Security guards can now see their schedule.");
                redirect(req, resp, "/published?weekId=" + weekId);
                return;
            } else {
                throw new ServiceException("Unknown roster action.");
            }
        } catch (ServiceException e) {
            flashError(req, e.getMessage());
        }
        String cell = param(req, "cell");
        redirect(req, resp, back + (cell.isEmpty() ? "" : "&cell=" + cell));
    }
}
