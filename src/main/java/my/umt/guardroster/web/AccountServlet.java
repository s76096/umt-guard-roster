package my.umt.guardroster.web;

import my.umt.guardroster.dao.UserGuardDao;
import my.umt.guardroster.model.Models.User;
import my.umt.guardroster.service.AuthService;
import my.umt.guardroster.service.ServiceException;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/** UI-03 User Accounts (FR-03). */
@WebServlet("/accounts")
public class AccountServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User admin = requireAdmin(req, resp);
        if (admin == null) return;
        String q = param(req, "q");
        String role = param(req, "role");
        String status = param(req, "status");
        req.setAttribute("users", UserGuardDao.listUsers(q, role, status));
        req.setAttribute("q", q);
        req.setAttribute("roleFilter", role);
        req.setAttribute("statusFilter", status);
        req.setAttribute("pageTitle", "User Accounts");
        forward(req, resp, "accounts");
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
                User created = AuthService.createAccount(param(req, "fullName"), param(req, "username"),
                        param(req, "email"), param(req, "role"), param(req, "tempPassword"));
                flash(req, "Account created: " + created.username + " (" + created.role + ").");
            } else if ("status".equals(action)) {
                Integer id = intParam(req, "userId");
                String status = param(req, "status");
                if (id == null) throw new ServiceException("Account was not found.");
                AuthService.setAccountStatus(admin.userId, id, status);
                flash(req, "Account status changed to " + status + ".");
            } else if ("reset".equals(action)) {
                Integer id = intParam(req, "userId");
                if (id == null) throw new ServiceException("Account was not found.");
                AuthService.resetPassword(id, param(req, "newPassword"));
                flash(req, "Password reset. Share the new temporary password securely.");
            } else {
                throw new ServiceException("Unknown account action.");
            }
        } catch (ServiceException e) {
            flashError(req, e.getMessage());
        }
        redirect(req, resp, "/accounts");
    }
}
