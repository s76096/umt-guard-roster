package my.umt.guardroster.web;

import my.umt.guardroster.model.Models.User;
import my.umt.guardroster.service.AuthService;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/** UI-01 Login and logout (FR-01, FR-02, FR-04). */
@WebServlet("/login")
public class AuthServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User u = currentUser(req);
        if (u != null) {
            redirect(req, resp, "Administrator".equals(u.role) ? "/dashboard" : "/schedule");
            return;
        }
        expose(req);
        req.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (!verifyCsrf(req)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Your session has expired. Refresh and try again.");
            return;
        }
        String username = param(req, "username");
        String password = req.getParameter("password") == null ? "" : req.getParameter("password");
        if (username.isEmpty() || password.isEmpty()) {
            req.setAttribute("error", "Enter both username and password.");
            req.setAttribute("username", username);
            expose(req);
            req.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(req, resp);
            return;
        }
        User user = AuthService.authenticate(username, password);
        if (user == null) {
            req.setAttribute("error", "Invalid username or password");
            req.setAttribute("username", username);
            expose(req);
            req.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(req, resp);
            return;
        }
        req.getSession(true).setAttribute("user", user);
        req.getSession().setMaxInactiveInterval(30 * 60);
        redirect(req, resp, "Administrator".equals(user.role) ? "/dashboard" : "/schedule");
    }
}
