package my.umt.guardroster.web;

import my.umt.guardroster.dao.ReferenceDao;
import my.umt.guardroster.model.Models.Checkpoint;
import my.umt.guardroster.model.Models.User;
import my.umt.guardroster.service.CheckpointService;
import my.umt.guardroster.service.ServiceException;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

/** UI-06 Checkpoints & Duty Posts (FR-09 to FR-11). */
@WebServlet("/checkpoints")
public class CheckpointServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User admin = requireAdmin(req, resp);
        if (admin == null) return;
        List<Checkpoint> posts = ReferenceDao.listCheckpoints();
        int active = 0, staff = 0;
        for (Checkpoint p : posts) {
            if (p.active) {
                active++;
                staff += p.requiredStaff;
            }
        }
        req.setAttribute("posts", posts);
        req.setAttribute("activeCount", active);
        req.setAttribute("staffPerShift", staff);
        req.setAttribute("weeklySlots", staff * 3 * 7);
        req.setAttribute("shifts", ReferenceDao.listShifts());
        req.setAttribute("pageTitle", "Checkpoints & Duty Posts");
        forward(req, resp, "checkpoints");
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
            if ("save".equals(action)) {
                Checkpoint p = new Checkpoint();
                p.checkpointId = intParam(req, "checkpointId") == null ? 0 : intParam(req, "checkpointId");
                p.name = param(req, "name");
                p.type = param(req, "type");
                p.location = param(req, "location");
                p.requiredStaff = intParam(req, "requiredStaff") == null ? -1 : intParam(req, "requiredStaff");
                p.notes = param(req, "notes");
                boolean editing = "update".equals(param(req, "mode")) && p.checkpointId > 0;
                CheckpointService.save(p, editing ? p.checkpointId : null);
                flash(req, editing ? "Post updated. New values apply to future rosters only." : "Post added as Active.");
            } else if ("delete".equals(action)) {
                Integer id = intParam(req, "checkpointId");
                if (id == null) throw new ServiceException("Post was not found.");
                CheckpointService.delete(id);
                flash(req, "Post deleted.");
            } else if ("deactivate".equals(action) || "activate".equals(action)) {
                Integer id = intParam(req, "checkpointId");
                if (id == null) throw new ServiceException("Post was not found.");
                boolean activate = "activate".equals(action);
                CheckpointService.setActive(id, activate);
                flash(req, "Post set to " + (activate ? "Active" : "Inactive") + ".");
            } else {
                throw new ServiceException("Unknown post action.");
            }
        } catch (ServiceException e) {
            flashError(req, e.getMessage());
        }
        redirect(req, resp, "/checkpoints");
    }
}
