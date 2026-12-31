package my.umt.guardroster.web;

import my.umt.guardroster.dao.UserGuardDao;
import my.umt.guardroster.model.Models.Guard;
import my.umt.guardroster.model.Models.User;
import my.umt.guardroster.service.GuardService;
import my.umt.guardroster.service.ServiceException;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

/** UI-04 Security Guards and UI-05 Guard Details & Leave (FR-05 to FR-08). */
@WebServlet("/guards")
public class GuardServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User admin = requireAdmin(req, resp);
        if (admin == null) return;
        String action = param(req, "action");
        if ("add".equals(action)) {
            req.setAttribute("formMode", "add");
            req.setAttribute("pageTitle", "Add Guard");
            forward(req, resp, "guard-form");
            return;
        }
        if ("edit".equals(action)) {
            Integer id = intParam(req, "id");
            Guard g = id == null ? null : UserGuardDao.findGuard(id);
            if (g == null) {
                flashError(req, "Guard was not found.");
                redirect(req, resp, "/guards");
                return;
            }
            req.setAttribute("formMode", "edit");
            req.setAttribute("guard", g);
            req.setAttribute("pageTitle", "Edit Guard");
            forward(req, resp, "guard-form");
            return;
        }
        if ("view".equals(action)) {
            Integer id = intParam(req, "id");
            Guard g = id == null ? null : UserGuardDao.findGuard(id);
            if (g == null) {
                flashError(req, "Guard was not found.");
                redirect(req, resp, "/guards");
                return;
            }
            req.setAttribute("guard", g);
            req.setAttribute("leaves", UserGuardDao.listLeaves(g.guardId));
            req.setAttribute("hasHistory", UserGuardDao.guardHasHistory(g.guardId));
            req.setAttribute("pageTitle", "Guard Details & Leave");
            forward(req, resp, "guard-detail");
            return;
        }
        String q = param(req, "q");
        String status = param(req, "status");
        List<Guard> guards = UserGuardDao.listGuards(q, status);
        int active = 0, inactive = 0, onLeave = 0;
        for (Guard g : guards) {
            if ("Active".equals(g.employmentStatus)) active++;
            else inactive++;
            if ("On leave".equals(g.derivedStatus)) onLeave++;
        }
        req.setAttribute("guards", guards);
        req.setAttribute("q", q);
        req.setAttribute("statusFilter", status);
        req.setAttribute("activeCount", active);
        req.setAttribute("inactiveCount", inactive);
        req.setAttribute("onLeaveCount", onLeave);
        req.setAttribute("pageTitle", "Security Guards");
        forward(req, resp, "guards");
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
        try {
            if ("create".equals(action)) {
                try {
                    GuardService.addGuard(param(req, "staffNo"), param(req, "fullName"), param(req, "phone"),
                            param(req, "email"), param(req, "joinDate"), param(req, "tempPassword"), param(req, "notes"));
                    flash(req, "Security guard added and linked login account created.");
                    redirect(req, resp, "/guards");
                } catch (ServiceException e) {
                    Guard form = new Guard();
                    form.staffNo = param(req, "staffNo");
                    form.fullName = param(req, "fullName");
                    form.phone = param(req, "phone");
                    form.email = param(req, "email");
                    form.joinDate = param(req, "joinDate");
                    form.notes = param(req, "notes");
                    req.setAttribute("formMode", "add");
                    req.setAttribute("guard", form);
                    req.setAttribute("tempPassword", param(req, "tempPassword"));
                    req.setAttribute("error", e.getMessage());
                    req.setAttribute("pageTitle", "Add Guard");
                    forward(req, resp, "guard-form");
                }
            } else if ("update".equals(action)) {
                Integer id = intParam(req, "guardId");
                if (id == null) throw new ServiceException("Guard was not found.");
                try {
                    GuardService.updateGuard(id, param(req, "staffNo"), param(req, "fullName"), param(req, "phone"),
                            param(req, "email"), param(req, "joinDate"), param(req, "notes"));
                    flash(req, "Guard details saved.");
                    redirect(req, resp, "/guards?action=view&id=" + id);
                } catch (ServiceException e) {
                    Guard form = UserGuardDao.findGuard(id);
                    if (form == null) throw e;
                    form.staffNo = param(req, "staffNo");
                    form.fullName = param(req, "fullName");
                    form.phone = param(req, "phone");
                    form.email = param(req, "email");
                    form.joinDate = param(req, "joinDate");
                    form.notes = param(req, "notes");
                    req.setAttribute("formMode", "edit");
                    req.setAttribute("guard", form);
                    req.setAttribute("error", e.getMessage());
                    req.setAttribute("pageTitle", "Edit Guard");
                    forward(req, resp, "guard-form");
                }
            } else if ("delete".equals(action)) {
                Integer id = intParam(req, "guardId");
                if (id == null) throw new ServiceException("Guard was not found.");
                GuardService.deleteGuard(id);
                flash(req, "Guard and linked account deleted.");
                redirect(req, resp, "/guards");
            } else if ("deactivate".equals(action) || "activate".equals(action)) {
                Integer id = intParam(req, "guardId");
                if (id == null) throw new ServiceException("Guard was not found.");
                String status = "activate".equals(action) ? "Active" : "Inactive";
                GuardService.setGuardStatus(id, status);
                flash(req, "Guard and linked account set to " + status + ".");
                redirect(req, resp, "/guards?action=view&id=" + id);
            } else if ("addLeave".equals(action)) {
                Integer id = intParam(req, "guardId");
                if (id == null) throw new ServiceException("Guard was not found.");
                String start = param(req, "startDate");
                String end = param(req, "endDate");
                List<String> conflicts = GuardService.addLeave(admin.userId, id, param(req, "leaveType"), start, end, param(req, "reason"));
                flash(req, "Approved leave saved.");
                if (!conflicts.isEmpty()) {
                    flashWarning(req, "Draft conflict: " + conflicts.size() + " existing draft assignment(s) fall on these dates ("
                            + conflicts.get(0) + (conflicts.size() > 1 ? "; ..." : "")
                            + "). Regenerate the draft in Roster Planning.");
                }
                redirect(req, resp, "/guards?action=view&id=" + id);
            } else if ("deleteLeave".equals(action)) {
                Integer id = intParam(req, "guardId");
                Integer leaveId = intParam(req, "leaveId");
                if (id == null || leaveId == null) throw new ServiceException("Leave record was not found.");
                GuardService.deleteLeave(id, leaveId);
                flash(req, "Leave record removed.");
                redirect(req, resp, "/guards?action=view&id=" + id);
            } else {
                throw new ServiceException("Unknown guard action.");
            }
        } catch (ServiceException e) {
            flashError(req, e.getMessage());
            Integer id = intParam(req, "guardId");
            if (id != null && ("addLeave".equals(action) || "deleteLeave".equals(action))) {
                redirect(req, resp, "/guards?action=view&id=" + id);
            } else {
                redirect(req, resp, "/guards");
            }
        }
    }
}
