package my.umt.guardroster.web;

import my.umt.guardroster.dao.RosterDao;
import my.umt.guardroster.model.Models.RosterSummary;
import my.umt.guardroster.model.Models.User;
import my.umt.guardroster.model.Models.Week;
import my.umt.guardroster.service.RecordService;
import my.umt.guardroster.service.RosterService;
import my.umt.guardroster.service.ServiceException;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** UI-12 Roster Records: search, read-only view and PDF/CSV export (FR-22 to FR-25). */
@WebServlet("/records")
public class RecordServlet extends BaseServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User admin = requireAdmin(req, resp);
        if (admin == null) return;
        String action = param(req, "action");
        if ("export".equals(action)) {
            Integer weekId = intParam(req, "weekId");
            String format = param(req, "format").toLowerCase();
            try {
                if (weekId == null) throw new ServiceException("Choose a roster record to export.");
                byte[] data;
                String type;
                String ext;
                if ("pdf".equals(format)) {
                    data = RecordService.exportPdf(weekId);
                    type = "application/pdf";
                    ext = "pdf";
                } else if ("csv".equals(format)) {
                    data = RecordService.exportCsv(weekId);
                    type = "text/csv; charset=UTF-8";
                    ext = "csv";
                } else {
                    throw new ServiceException("Export format must be PDF or CSV.");
                }
                Week w = RecordService.getRecord(weekId);
                String filename = "roster-" + w.startDate + "." + ext;
                resp.setContentType(type);
                resp.setHeader("Content-Disposition", "attachment; filename=\"" + filename + "\"");
                resp.setContentLength(data.length);
                resp.getOutputStream().write(data);
                resp.getOutputStream().flush();
            } catch (ServiceException e) {
                flashError(req, e.getMessage() + " No partial file was created.");
                redirect(req, resp, "/records");
            }
            return;
        }
        if ("view".equals(action)) {
            Integer weekId = intParam(req, "weekId");
            try {
                if (weekId == null) throw new ServiceException("Roster record was not found.");
                Week record = RecordService.getRecord(weekId);
                RosterSummary summary = RosterService.summary(record);
                req.setAttribute("record", record);
                req.setAttribute("summary", summary);
                req.setAttribute("assignments", RosterDao.getAssignments(weekId));
                req.setAttribute("approval", RosterDao.getApproval(weekId));
                req.setAttribute("pageTitle", "Roster Record");
                forward(req, resp, "record-view");
            } catch (ServiceException e) {
                flashError(req, e.getMessage());
                redirect(req, resp, "/records");
            }
            return;
        }
        String status = param(req, "status");
        String from = param(req, "from");
        String to = param(req, "to");
        List<Week> records = new ArrayList<Week>();
        try {
            records = RecordService.search(status, from, to);
        } catch (ServiceException e) {
            flashError(req, e.getMessage());
        }
        int published = 0, archived = 0;
        try {
            for (Week w : RecordService.search("", "", "")) {
                if ("Published".equals(w.status)) published++;
                if ("Archived".equals(w.status)) archived++;
            }
        } catch (ServiceException ignored) {
        }
        req.setAttribute("records", records);
        req.setAttribute("publishedCount", published);
        req.setAttribute("archivedCount", archived);
        req.setAttribute("statusFilter", status);
        req.setAttribute("from", from);
        req.setAttribute("to", to);
        req.setAttribute("pageTitle", "Roster Records");
        forward(req, resp, "records");
    }
}
