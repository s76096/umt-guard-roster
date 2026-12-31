package my.umt.guardroster.web;

import my.umt.guardroster.model.Models.User;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.util.UUID;

/** Shared controller helpers: session role checks, flash messages, CSRF tokens and view forwarding. */
public abstract class BaseServlet extends HttpServlet {

    protected User currentUser(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session == null) return null;
        Object u = session.getAttribute("user");
        return u instanceof User ? (User) u : null;
    }

    protected User requireAdmin(HttpServletRequest req, HttpServletResponse resp) throws IOException, ServletException {
        User u = currentUser(req);
        if (u == null) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return null;
        }
        if (!"Administrator".equals(u.role)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Access denied. This page is for administrators only.");
            return null;
        }
        return u;
    }

    protected User requireGuard(HttpServletRequest req, HttpServletResponse resp) throws IOException, ServletException {
        User u = currentUser(req);
        if (u == null) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return null;
        }
        if (!"Security Guard".equals(u.role)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Access denied. This page is for security guards only.");
            return null;
        }
        return u;
    }

    protected String csrf(HttpServletRequest req) {
        HttpSession session = req.getSession(true);
        String token = (String) session.getAttribute("csrf");
        if (token == null) {
            token = UUID.randomUUID().toString().replace("-", "");
            session.setAttribute("csrf", token);
        }
        return token;
    }

    protected boolean verifyCsrf(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session == null) return false;
        Object expected = session.getAttribute("csrf");
        String actual = req.getParameter("csrf");
        return expected != null && expected.equals(actual);
    }

    protected void expose(HttpServletRequest req) {
        csrf(req);
        HttpSession session = req.getSession();
        Object success = session.getAttribute("flash");
        if (success != null) {
            req.setAttribute("flash", success);
            session.removeAttribute("flash");
        }
        Object error = session.getAttribute("flashError");
        if (error != null) {
            req.setAttribute("flashError", error);
            session.removeAttribute("flashError");
        }
        Object warning = session.getAttribute("flashWarning");
        if (warning != null) {
            req.setAttribute("flashWarning", warning);
            session.removeAttribute("flashWarning");
        }
    }

    protected void flash(HttpServletRequest req, String message) {
        req.getSession(true).setAttribute("flash", message);
    }

    protected void flashError(HttpServletRequest req, String message) {
        req.getSession(true).setAttribute("flashError", message);
    }

    protected void flashWarning(HttpServletRequest req, String message) {
        req.getSession(true).setAttribute("flashWarning", message);
    }

    protected void forward(HttpServletRequest req, HttpServletResponse resp, String view) throws ServletException, IOException {
        expose(req);
        req.getRequestDispatcher("/WEB-INF/views/" + view + ".jsp").forward(req, resp);
    }

    protected void redirect(HttpServletRequest req, HttpServletResponse resp, String path) throws IOException {
        resp.sendRedirect(req.getContextPath() + path);
    }

    protected String param(HttpServletRequest req, String name) {
        String v = req.getParameter(name);
        return v == null ? "" : v.trim();
    }

    protected Integer intParam(HttpServletRequest req, String name) {
        String v = param(req, name);
        try {
            return v.isEmpty() ? null : Integer.valueOf(v);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
