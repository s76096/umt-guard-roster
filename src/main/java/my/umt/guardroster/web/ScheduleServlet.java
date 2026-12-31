package my.umt.guardroster.web;

import my.umt.guardroster.model.Models.ScheduleView;
import my.umt.guardroster.model.Models.User;
import my.umt.guardroster.service.RosterService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/** UI-13 Guard My Schedule: only the logged-in guard's own Published assignments (FR-20). */
@WebServlet("/schedule")
public class ScheduleServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User guard = requireGuard(req, resp);
        if (guard == null) return;
        if (guard.guardId == null) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "This account is not linked to a guard profile.");
            return;
        }
        ScheduleView view = RosterService.guardSchedule(guard.guardId, param(req, "week"));
        req.setAttribute("view", view);
        req.setAttribute("pageTitle", "My Schedule");
        forward(req, resp, "schedule");
    }
}
