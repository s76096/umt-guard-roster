package my.umt.guardroster.web;

import my.umt.guardroster.dao.ReferenceDao;
import my.umt.guardroster.dao.RosterDao;
import my.umt.guardroster.db.Database;
import my.umt.guardroster.model.Models.Assignment;
import my.umt.guardroster.model.Models.RosterSummary;
import my.umt.guardroster.model.Models.User;
import my.umt.guardroster.model.Models.Week;
import my.umt.guardroster.service.RosterService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** UI-11 Published Roster: read-only published/archived view with filters (FR-21, FR-19 result). */
@WebServlet("/published")
public class PublishedServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User admin = requireAdmin(req, resp);
        if (admin == null) return;
        Database.archiveEndedWeeks();
        List<Week> weeks = RosterDao.listWeeksForRecord(null, null, null);
        Week selected = null;
        Integer weekId = intParam(req, "weekId");
        if (weekId != null) {
            Week candidate = RosterDao.findWeekById(weekId);
            if (candidate != null && ("Published".equals(candidate.status) || "Archived".equals(candidate.status))) selected = candidate;
        }
        if (selected == null && !weeks.isEmpty()) selected = weeks.get(0);
        List<Assignment> assignments = new ArrayList<Assignment>();
        RosterSummary summary = null;
        String shiftFilter = param(req, "shift");
        String postFilter = param(req, "post");
        String guardFilter = param(req, "guard");
        if (selected != null) {
            summary = RosterService.summary(selected);
            for (Assignment a : RosterDao.getAssignments(selected.weekId)) {
                if (!shiftFilter.isEmpty() && !shiftFilter.equals(a.shiftCode)) continue;
                if (!postFilter.isEmpty() && !postFilter.equals(String.valueOf(a.checkpointId))) continue;
                if (!guardFilter.isEmpty()) {
                    String q = guardFilter.toLowerCase();
                    if (!a.guardName.toLowerCase().contains(q) && !a.staffNo.toLowerCase().contains(q)) continue;
                }
                assignments.add(a);
            }
        }
        req.setAttribute("weeks", weeks);
        req.setAttribute("selected", selected);
        req.setAttribute("summary", summary);
        req.setAttribute("assignments", assignments);
        req.setAttribute("shifts", ReferenceDao.listShifts());
        req.setAttribute("posts", ReferenceDao.listCheckpoints());
        req.setAttribute("shiftFilter", shiftFilter);
        req.setAttribute("postFilter", postFilter);
        req.setAttribute("guardFilter", guardFilter);
        req.setAttribute("pageTitle", "Published Roster");
        forward(req, resp, "published");
    }
}
