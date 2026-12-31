package my.umt.guardroster.web;

import my.umt.guardroster.dao.ReferenceDao;
import my.umt.guardroster.dao.RosterDao;
import my.umt.guardroster.db.Database;
import my.umt.guardroster.model.Models.Checkpoint;
import my.umt.guardroster.model.Models.DashboardStats;
import my.umt.guardroster.model.Models.RosterSummary;
import my.umt.guardroster.model.Models.User;
import my.umt.guardroster.model.Models.Week;
import my.umt.guardroster.service.RosterService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/** UI-02 Admin Dashboard: summary cards, week-at-a-glance and recent records. */
@WebServlet("/dashboard")
public class DashboardServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User admin = requireAdmin(req, resp);
        if (admin == null) return;
        Database.archiveEndedWeeks();
        DashboardStats stats = new DashboardStats();
        stats.activeGuards = RosterDao.countActiveGuards();
        for (Checkpoint p : ReferenceDao.listCheckpoints()) {
            if (p.active) {
                stats.activePosts++;
                stats.staffPerShift += p.requiredStaff;
            }
        }
        stats.weeklySlots = stats.staffPerShift * 3 * 7;
        stats.draftWeeks = RosterDao.countWeeks("Draft");
        stats.publishedWeeks = RosterDao.countWeeks("Published");
        stats.archivedWeeks = RosterDao.countWeeks("Archived");
        Week draft = RosterDao.latestDraftWeek();
        stats.latestDraft = draft;
        if (draft != null) {
            RosterSummary s = RosterService.summary(draft);
            stats.latestSummary = s;
            stats.uncoveredSlots = s.unfilledSlots;
            stats.glanceCells = s.cells;
        }
        stats.recentRecords = RosterDao.listRecentRecords(5);
        req.setAttribute("stats", stats);
        req.setAttribute("pageTitle", "Dashboard");
        forward(req, resp, "dashboard");
    }
}
