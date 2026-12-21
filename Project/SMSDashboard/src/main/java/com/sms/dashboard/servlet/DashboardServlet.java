package com.sms.dashboard.servlet;

import java.io.IOException;
import java.io.PrintWriter;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.sms.dashboard.dao.SmsBulkDao;
import com.sms.dashboard.dao.SmsReportDao;
import com.sms.dashboard.model.SmsReport;
import com.sms.dashboard.service.SmsService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet("/dashboard")
public class DashboardServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final String[] FILTER_KEYS = {"fromTime", "toTime", "status", "center", "reply", "q", "size"};
    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final transient SmsReportDao reportDao = new SmsReportDao();
    private final transient SmsBulkDao bulkDao = new SmsBulkDao();
    private final transient SmsService service = new SmsService();

    /** Allowed page sizes: 10, 25 or 50. */
    private static int pageSize(HttpServletRequest req) {
        try {
            int n = Integer.parseInt(trim(req.getParameter("size")));
            if (n == 10 || n == 25 || n == 50) return n;
        } catch (NumberFormatException ignored) {
            // fall through to the default
        }
        return DEFAULT_PAGE_SIZE;
    }

    private static String trim(String s) { return s == null ? "" : s.trim(); }

    private static String enc(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }

    private SmsReportDao.Filter filterFrom(HttpServletRequest req) {
        SmsReportDao.Filter f = new SmsReportDao.Filter();
        f.fromTime = SmsService.parseDateTime(req.getParameter("fromTime"));
        f.toTime = SmsService.parseDateTime(req.getParameter("toTime"));
        f.status = trim(req.getParameter("status"));
        f.center = trim(req.getParameter("center"));
        f.reply = trim(req.getParameter("reply"));
        f.q = trim(req.getParameter("q"));
        return f;
    }

    /** Query string of the active filters (no page/export) so links and CSV keep them. */
    private String queryString(HttpServletRequest req, boolean withStatus) {
        StringBuilder sb = new StringBuilder();
        for (String k : FILTER_KEYS) {
            if (!withStatus && "status".equals(k)) continue;
            String v = trim(req.getParameter(k));
            if (!v.isEmpty()) sb.append(sb.length() > 0 ? "&" : "").append(k).append('=').append(enc(v));
        }
        return sb.toString();
    }

    private static String prefix(String qs) { return qs.isEmpty() ? "" : qs + "&"; }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            SmsReportDao.Filter f = filterFrom(req);
            if ("csv".equals(req.getParameter("export"))) {
                exportCsv(resp, f);
                return;
            }
            int pageSize = pageSize(req);
            int total = reportDao.count(f);
            int pages = Math.max(1, (int) Math.ceil(total / (double) pageSize));
            int pageNo;
            try {
                pageNo = Integer.parseInt(trim(req.getParameter("page")));
            } catch (NumberFormatException e) {
                pageNo = 1;
            }
            pageNo = Math.min(Math.max(1, pageNo), pages);

            List<SmsReport> rows = reportDao.search(f, pageSize, (pageNo - 1) * pageSize);
            Map<String, Integer> raw = reportDao.statusCounts(f);
            Map<String, Integer> counts = new LinkedHashMap<>();
            counts.put("ALL", raw.values().stream().mapToInt(Integer::intValue).sum());
            counts.putAll(raw);

            String qs = queryString(req, true);
            String qsNoStatus = queryString(req, false);
            Map<String, String> statusLinks = new LinkedHashMap<>();
            for (String s : counts.keySet()) statusLinks.put(s, "/dashboard?" + prefix(qsNoStatus) + "status=" + enc(s));

            List<Long> bulkIds = rows.stream().filter(SmsReport::isBulk).map(SmsReport::getId).collect(Collectors.toList());

            if (f.fromTime != null && f.toTime != null && f.fromTime.after(f.toTime) && req.getAttribute("flashError") == null)
                req.setAttribute("flashError", "'From' is later than 'To' - no messages can match that window.");

            req.setAttribute("rows", rows);
            req.setAttribute("bulkSummary", bulkDao.summaries(bulkIds));
            req.setAttribute("counts", counts);
            req.setAttribute("statusLinks", statusLinks);
            req.setAttribute("centers", reportDao.distinctCenters());
            req.setAttribute("total", total);
            req.setAttribute("pages", pages);
            req.setAttribute("pageNo", pageNo);
            req.setAttribute("qsPrefix", prefix(qs));
            req.setAttribute("backQs", prefix(qs) + "page=" + pageNo);
            req.getRequestDispatcher("/WEB-INF/jsp/dashboard.jsp").forward(req, resp);
        } catch (SQLException e) {
            throw new ServletException("Dashboard query failed", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession();
        String action = trim(req.getParameter("action"));
        try {
            switch (action) {
                case "retry":
                    session.setAttribute("flash", service.retry(Long.parseLong(trim(req.getParameter("id")))));
                    break;
                case "retryAll":
                    session.setAttribute("flash", service.retryAllFailed());
                    break;
                case "logReply": {
                    long id = Long.parseLong(trim(req.getParameter("id")));
                    String text = trim(req.getParameter("replyText"));
                    if (text.isEmpty()) session.setAttribute("flashError", "Reply text cannot be empty.");
                    else if (service.logReply(id, text)) session.setAttribute("flash", "Reply logged for message #" + id + ".");
                    else session.setAttribute("flashError", "Message #" + id + " was not found.");
                    break;
                }
                default:
                    session.setAttribute("flashError", "Unknown action.");
            }
        } catch (NumberFormatException e) {
            session.setAttribute("flashError", "Invalid message id.");
        } catch (SQLException e) {
            throw new ServletException("Dashboard action failed", e);
        }
        String back = trim(req.getParameter("back")).replaceAll("[\\r\\n]", "");
        if (back.length() > 1000) back = "";
        resp.sendRedirect(req.getContextPath() + "/dashboard" + (back.isEmpty() ? "" : "?" + back));
    }

    private void exportCsv(HttpServletResponse resp, SmsReportDao.Filter f) throws SQLException, IOException {
        List<SmsReport> rows = reportDao.search(f, 100000, 0);
        resp.setContentType("text/csv; charset=UTF-8");
        resp.setHeader("Content-Disposition", "attachment; filename=\"sms_report_" + LocalDate.now() + ".csv\"");
        PrintWriter w = resp.getWriter();
        w.write('\uFEFF');
        w.write("ID,Date/Time,Phone,Center,Type,Title,Message,Header,Template ID,Status,Retries,Error,Replied,Reply Text,Replied At\r\n");
        for (SmsReport r : rows) {
            w.write(String.join(",",
                    csv(r.getId()), csv(ts(r.getDateTime())), csv(r.getPhone()), csv(r.getConvName()), csv(r.getMsgType()),
                    csv(r.getTitle()), csv(r.getMessageBody()), csv(r.getHeaderName()), csv(r.getTemplateId()), csv(r.getStatus()),
                    csv(r.getRetryCount()), csv(r.getLastError()), csv(r.isReplied() ? "yes" : "no"), csv(r.getReplyText()),
                    csv(ts(r.getRepliedAt()))));
            w.write("\r\n");
        }
        w.flush();
    }

    private static String ts(Timestamp t) { return t == null ? "" : t.toLocalDateTime().format(TS); }

    /** Quotes a CSV field and defuses spreadsheet formula injection. */
    private static String csv(Object o) {
        if (o == null) return "";
        String s = o.toString();
        if (!s.isEmpty() && "=+-@\t\r".indexOf(s.charAt(0)) >= 0) s = "'" + s;
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }
}
