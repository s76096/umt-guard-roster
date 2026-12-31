package my.umt.guardroster.web;

import my.umt.guardroster.dao.ReferenceDao;
import my.umt.guardroster.model.Models.Rule;
import my.umt.guardroster.model.Models.User;
import my.umt.guardroster.service.RosterService;
import my.umt.guardroster.service.ServiceException;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/** UI-07 Scheduling Rules (FR-12). */
@WebServlet("/rules")
public class RuleServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User admin = requireAdmin(req, resp);
        if (admin == null) return;
        req.setAttribute("rule", ReferenceDao.getActiveRule());
        req.setAttribute("pageTitle", "Scheduling Rules");
        forward(req, resp, "rules");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User admin = requireAdmin(req, resp);
        if (admin == null) return;
        if (!verifyCsrf(req)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Your session has expired. Refresh and try again.");
            return;
        }
        Rule form = new Rule();
        form.ruleId = intParam(req, "ruleId") == null ? 0 : intParam(req, "ruleId");
        form.ruleName = param(req, "ruleName");
        form.targetShifts = intParam(req, "targetShifts") == null ? -1 : intParam(req, "targetShifts");
        form.maxShifts = intParam(req, "maxShifts") == null ? -1 : intParam(req, "maxShifts");
        form.targetPerShiftType = intParam(req, "targetPerShiftType") == null ? -1 : intParam(req, "targetPerShiftType");
        form.targetRestDays = intParam(req, "targetRestDays") == null ? -1 : intParam(req, "targetRestDays");
        form.maxSamePost = intParam(req, "maxSamePost") == null ? -1 : intParam(req, "maxSamePost");
        try {
            RosterService.saveRule(form, admin.userId);
            flash(req, "Scheduling rule saved. The next generation uses these values.");
            redirect(req, resp, "/rules");
        } catch (ServiceException e) {
            req.setAttribute("rule", form);
            req.setAttribute("error", e.getMessage());
            req.setAttribute("pageTitle", "Scheduling Rules");
            forward(req, resp, "rules");
        }
    }
}
