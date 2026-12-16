package in.nic.sms.web;

import in.nic.sms.dao.SmsReportDao;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.UncheckedIOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

public class DashboardServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final SmsReportDao reports = new SmsReportDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        SmsReportDao.Filter f = filter(req);
        if ("csv".equals(req.getParameter("export"))) {
            csv(res, f);
            return;
        }
        int size = pageSize(req);
        long total = reports.count(f);
        long pages = Math.max(1, (total + size - 1) / size);
        long page = Math.min(pages, Math.max(1, Web.number(req, "page", 1)));

        req.setAttribute("rows", reports.page(f, size, (page - 1) * size));
        req.setAttribute("counts", reports.statusCounts(f));
        req.setAttribute("centers", reports.centers());
        req.setAttribute("types", reports.types());
        req.setAttribute("fromTime", Web.param(req, "fromTime", 19));
        req.setAttribute("toTime", Web.param(req, "toTime", 19));
        req.setAttribute("total", total);
        req.setAttribute("pages", pages);
        req.setAttribute("page", page);
        req.setAttribute("first", Math.max(1, page - 2));
        req.setAttribute("last", Math.min(pages, page + 2));
        req.setAttribute("pageSize", size);
        req.setAttribute("qs", query(req, true));
        req.setAttribute("cardQs", query(req, false));
        Web.view(req, res, "dashboard");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        String action = Web.param(req, "action", 20);
        long id = Web.number(req, "id", 0);
        String message;
        if ("retry".equals(action)) {
            message = reports.requeue(id) ? "Message " + id + " queued for retry."
                    : "Message " + id + " is not eligible for retry.";
        } else if ("retryAll".equals(action)) {
            message = reports.requeueAllFailed(filter(req)) + " failed message(s) queued for retry.";
        } else if ("reply".equals(action)) {
            String text = Web.param(req, "replyText", 2000);
            if (text.isEmpty()) {
                message = "Enter the reply text before saving.";
            } else {
                message = reports.recordReply(id, text) ? "Reply saved for message " + id + "."
                        : "Replies can be recorded only for sent messages.";
            }
        } else {
            message = "Unknown action.";
        }
        Web.redirect(req, res, "/dashboard?" + query(req, true) + "&page=" + Web.number(req, "page", 1), message);
    }

    private SmsReportDao.Filter filter(HttpServletRequest req) {
        SmsReportDao.Filter f = new SmsReportDao.Filter();
        f.from = date(Web.param(req, "fromTime", 19), false);
        f.to = date(Web.param(req, "toTime", 19), true);
        f.status = Web.param(req, "status", 30);
        f.center = Web.param(req, "center", 120);
        f.type = Web.param(req, "type", 50);
        f.q = Web.param(req, "q", 100);
        f.repliedOnly = "1".equals(req.getParameter("repliedOnly"));
        return f;
    }

    private static LocalDateTime date(String value, boolean end) {
        if (value.isEmpty()) return null;
        try {
            LocalDateTime d = LocalDateTime.parse(value);
            // The picker has minute precision, so "To 10:30" includes 10:30:59
            return end && value.length() == 16 ? d.plusSeconds(59) : d;
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    private static int pageSize(HttpServletRequest req) {
        long n = Web.number(req, "pageSize", 10);
        return n == 25 || n == 50 || n == 100 ? (int) n : 10;
    }

    private static String query(HttpServletRequest req, boolean withStatus) {
        StringBuilder s = new StringBuilder("pageSize=" + pageSize(req));
        for (String k : new String[] {"fromTime", "toTime", "status", "center", "type", "q", "repliedOnly"}) {
            String v = Web.param(req, k, 120);
            if (!v.isEmpty() && (withStatus || !"status".equals(k))) {
                s.append('&').append(k).append('=').append(URLEncoder.encode(v, StandardCharsets.UTF_8));
            }
        }
        return s.toString();
    }

    private void csv(HttpServletResponse res, SmsReportDao.Filter f) throws IOException {
        res.setContentType("text/csv; charset=UTF-8");
        res.setHeader("Content-Disposition", "attachment; filename=\"sms-report.csv\"");
        PrintWriter out = res.getWriter();
        out.write('\uFEFF');
        row(out, "ID", "Date/Time", "Phone", "Employee code", "Center", "Convenor", "Type", "Title", "Message",
                "Status", "Retries", "Last error", "Reply", "Replied at");
        try {
            reports.forEach(f, m -> {
                row(out, String.valueOf(m.getId()), m.getDateTimeText(), m.getPhone(), m.getEmpCode(),
                        m.getConvName(), m.getConvenor(), m.getMsgType(), m.getTitle(), m.getMessage(),
                        m.getStatus(), String.valueOf(m.getRetryCount()), m.getLastError(), m.getReplyText(),
                        m.getRepliedAtText());
                if (out.checkError()) throw new UncheckedIOException(new IOException("Download cancelled"));
            });
        } catch (UncheckedIOException e) {
            log("CSV download stopped", e);
        }
    }

    private static void row(PrintWriter out, String... cells) {
        for (int i = 0; i < cells.length; i++) {
            String v = cells[i] == null ? "" : cells[i];
            // Stop spreadsheet apps from treating text as a formula
            if (!v.isEmpty() && "=+-@\t\r".indexOf(v.charAt(0)) >= 0) v = "'" + v;
            out.write((i == 0 ? "\"" : ",\"") + v.replace("\"", "\"\"") + "\"");
        }
        out.write("\r\n");
    }
}
