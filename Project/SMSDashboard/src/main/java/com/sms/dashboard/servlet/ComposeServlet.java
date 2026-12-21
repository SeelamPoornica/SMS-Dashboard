package com.sms.dashboard.servlet;

import java.io.IOException;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.sms.dashboard.dao.DltTemplateDao;
import com.sms.dashboard.dao.SmsBulkDao;
import com.sms.dashboard.dao.SmsReportDao;
import com.sms.dashboard.model.DltTemplate;
import com.sms.dashboard.model.SmsReport;
import com.sms.dashboard.model.User;
import com.sms.dashboard.service.SmsService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/compose")
public class ComposeServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final String[] FIELDS = {"mode", "phones", "conv_name", "header_name", "template_id", "title", "message",
            "date_meet", "time_meet", "venue_meet", "dispatch"};

    private final transient DltTemplateDao templateDao = new DltTemplateDao();
    private final transient SmsReportDao reportDao = new SmsReportDao();
    private final transient SmsBulkDao bulkDao = new SmsBulkDao();
    private final transient SmsService service = new SmsService();

    private static boolean blank(String s) { return s == null || s.isBlank(); }

    private static String p(HttpServletRequest r, String k) { return r.getParameter(k) == null ? "" : r.getParameter(k).trim(); }

    private static DltTemplate find(List<DltTemplate> list, String templateId) {
        if (blank(templateId)) return null;
        for (DltTemplate t : list) if (templateId.equals(t.getTemplateId())) return t;
        return null;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User user = (User) req.getSession().getAttribute("user");
        try {
            List<DltTemplate> templates = templateDao.findActive();
            Map<String, String> form = new LinkedHashMap<>();
            form.put("dispatch", SmsService.MODE_NOW);
            form.put("mode", "single");

            SmsReport src = null;
            String reuse = p(req, "reuseId");
            if (!reuse.isEmpty()) {
                try {
                    src = reportDao.findById(Long.parseLong(reuse));
                } catch (NumberFormatException ignored) {
                    src = null;
                }
            }
            if (src != null) { // "Reuse / Send Again" from the dashboard
                form.put("mode", src.isBulk() ? "bulk" : "single");
                form.put("phones", src.isBulk() ? String.join("\n", bulkDao.findPhones(src.getId())) : src.getPhone());
                form.put("conv_name", src.getConvName());
                form.put("header_name", src.getHeaderName());
                form.put("template_id", src.getTemplateId());
                form.put("title", src.getTitle());
                form.put("message", src.getMessageBody());
                form.put("date_meet", src.getDateMeet());
                form.put("time_meet", src.getTimeMeet());
                form.put("venue_meet", src.getVenueMeet());
            } else {
                // Resolution order: query parameter -> active DLT template -> logged-in user's ws_login profile
                String tid = p(req, "templateId");
                if (blank(tid)) tid = user.getTemplateId();
                DltTemplate tpl = find(templates, tid);
                String header = p(req, "header");
                if (blank(header)) header = tpl != null ? tpl.getHeaderName() : user.getHeaderName();
                String message = p(req, "message");
                if (blank(message) && tpl != null) message = tpl.getBody();
                String center = p(req, "center");
                if (blank(center)) center = user.getConvName();
                form.put("phones", p(req, "phone"));
                form.put("conv_name", center);
                form.put("header_name", header);
                form.put("template_id", tid);
                form.put("message", message);
                form.put("title", p(req, "title"));
                if (SmsService.parsePhones(p(req, "phone")).size() > 1) form.put("mode", "bulk");
            }
            req.setAttribute("form", form);
            req.setAttribute("templates", templates);
            req.getRequestDispatcher("/WEB-INF/jsp/compose.jsp").forward(req, resp);
        } catch (SQLException e) {
            throw new ServletException("Could not load compose defaults", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        User user = (User) req.getSession().getAttribute("user");
        Map<String, String> form = new LinkedHashMap<>();
        for (String k : FIELDS) form.put(k, req.getParameter(k) == null ? "" : req.getParameter(k));
        try {
            List<String> errors = service.validate(form);
            if (!errors.isEmpty()) {
                req.setAttribute("errors", errors);
                req.setAttribute("form", form);
                req.setAttribute("templates", templateDao.findActive());
                req.getRequestDispatcher("/WEB-INF/jsp/compose.jsp").forward(req, resp);
                return;
            }
            SmsReport r = service.createAndDispatch(form, user.getUsername());
            String msg = "SMS #" + r.getId() + " created (" + r.getMsgType() + ") - status: " + r.getStatus() + ".";
            if ("bulk".equals(form.get("mode"))) {
                long invalid = SmsService.parsePhones(form.get("phones")).stream().filter(n -> !SmsService.isValidPhone(n)).count();
                if (invalid > 0) msg += " " + invalid + " invalid number(s) will be marked 'invalid'.";
            }
            req.getSession().setAttribute("flash", msg);
            resp.sendRedirect(req.getContextPath() + "/dashboard");
        } catch (SQLException e) {
            throw new ServletException("Could not save/dispatch SMS", e);
        }
    }
}
