package in.nic.sms.web;

import in.nic.sms.dao.SmsReportDao;
import in.nic.sms.dao.TemplateDao;
import in.nic.sms.service.SmsDispatchService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import mode.SmsReport;
import mode.Template;

public class ComposeServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final int MAX_RECIPIENTS = 1000;
    private static final int MAX_IMMEDIATE = 20;
    private final SmsReportDao reports = new SmsReportDao();
    private final TemplateDao templates = new TemplateDao();
    private final SmsDispatchService dispatcher = new SmsDispatchService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        req.setAttribute("templates", templates.list(true));
        Web.view(req, res, "compose");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        List<Template> active = templates.list(true);
        String header = Web.param(req, "headerName", 32);
        String templateId = Web.param(req, "templateId", 64);
        long chosen = Web.number(req, "template", 0);
        boolean found = chosen == 0;
        for (Template t : active) {
            if (t.getId() == chosen) {
                // The database, not the browser, decides the IDs for a chosen template
                header = t.getHeaderName();
                templateId = t.getTemplateId();
                found = true;
            }
        }
        String message = Web.param(req, "message", 1001);
        Set<String> phones = new LinkedHashSet<>();
        List<String> invalid = new ArrayList<>();
        String mode = req.getParameter("mode"); 
        String raw = "single".equals(mode) ? req.getParameter("singleRecipient") : req.getParameter("bulkRecipients");
        // Fallback: Handles direct redirects via URL params (e.g. ?recipients=9876543210 from Users or Dashboard) 
        if (raw == null || raw.trim().isEmpty()) { 
        	raw = req.getParameter("recipients"); 
        	} 
        for (String part : (raw == null ? "" : raw).split("[,;\\\\r\\\\n]+")) { 
        	String p = part.replaceAll("[\\\\s-]", ""); 
        	if (p.isEmpty()) continue; 
        	if (p.matches("[0-9]{10}")) phones.add(p); 
        	// Validates exact 10-digit numbers 
        	else if (invalid.size() < 5) invalid.add(p); 
        	
        }

        String error = null;
        if (!found) error = "That template is no longer active. Choose another.";
        else if (!invalid.isEmpty()) error = "These are not 10-digit numbers: " + String.join(", ", invalid);
        else if (phones.isEmpty()) error = "Add at least one recipient.";
        else if (phones.size() > MAX_RECIPIENTS) error = "Send at most " + MAX_RECIPIENTS + " recipients at a time.";
        else if (header.isEmpty() || templateId.isEmpty()) error = "Header and DLT template ID are required.";
        else if (message.isEmpty() || message.length() > 1000) error = "Enter a message of 1 to 1000 characters.";
        else if (message.contains("{#var#}")) error = "Replace every {#var#} in the message.";

        if (error != null) {
            req.setAttribute("error", error);
            req.setAttribute("templates", active);
            Web.view(req, res, "compose");
            return;
        }

        LocalDateTime now = LocalDateTime.now();
        List<SmsReport> rows = new ArrayList<>();
        for (String phone : phones) {
            SmsReport r = new SmsReport();
            r.setDateTime(now);
            r.setPhone(phone);
            r.setStatus("inqueue");
            r.setMessage(message);
            r.setHeaderName(header);
            r.setTemplateId(templateId);
            r.setMsgType(Web.param(req, "msgType", 50));
            r.setTitle(Web.param(req, "title", 200));
            r.setDateMeet(Web.param(req, "dateMeet", 40));
            r.setTimeMeet(Web.param(req, "timeMeet", 40));
            r.setVenueMeet(Web.param(req, "venueMeet", 150));
            r.setEmpCode(phones.size() == 1 ? Web.param(req, "empCode", 50) : "");
            r.setConvenor(Web.param(req, "convenor", 120));
            r.setTitleLabel(Web.param(req, "titleLabel", 150));
            r.setConvName(Web.param(req, "convName", 120));
            rows.add(r);
        }
        List<Long> ids = reports.insert(rows, rows.size() > 1);

        String result = ids.size() + " message(s) queued for the background sender.";
        if ("now".equals(req.getParameter("delivery"))) {
            if (ids.size() > MAX_IMMEDIATE) {
                result = ids.size() + " messages queued. Immediate send is limited to " + MAX_IMMEDIATE + ".";
            } else {
                int sent = 0;
                for (long id : ids) {
                    dispatcher.dispatch(id);
                    if ("sent".equals(reports.find(id).getStatus())) sent++;
                }
                result = sent + " of " + ids.size() + " sent. Check the dashboard for any others.";
            }
        }
        Web.redirect(req, res, "/dashboard", result);
    }
}
