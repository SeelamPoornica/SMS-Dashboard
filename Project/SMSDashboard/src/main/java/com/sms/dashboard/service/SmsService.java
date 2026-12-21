package com.sms.dashboard.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.sms.dashboard.dao.SmsBulkDao;
import com.sms.dashboard.dao.SmsReportDao;
import com.sms.dashboard.model.SmsBulk;
import com.sms.dashboard.model.SmsReport;
import com.sms.dashboard.util.DbConnectionManager;
import com.sms.dashboard.util.GatewayClient;

/**
 * Business logic: time parsing, single/bulk dispatch, gateway delivery, resume-safe retries and reply logging.
 * Compose form map keys: mode, phones, conv_name, header_name, template_id, title, message,
 * date_meet, time_meet, venue_meet, dispatch (now | queue | draft).
 */
public class SmsService {
    public static final String MODE_NOW = "now", MODE_QUEUE = "queue", MODE_DRAFT = "draft";

    private final SmsReportDao reportDao = new SmsReportDao();
    private final SmsBulkDao bulkDao = new SmsBulkDao();
    private final GatewayClient gateway = new GatewayClient();

    // ---------------------------------------------------------------- helpers

    /** Parses "2026-12-15T08:00" (datetime-local) into a Timestamp; blank/invalid -> null. */
    public static Timestamp parseDateTime(String s) {
        if (s == null || s.isBlank()) return null;
        try {
            return Timestamp.valueOf(LocalDateTime.parse(s.trim()));
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    /** Keeps digits only; strips a leading 91 (12 digits) or 0 (11 digits). */
    public static String normalizePhone(String raw) {
        if (raw == null) return "";
        String d = raw.replaceAll("\\D", "");
        if (d.length() == 12 && d.startsWith("91")) d = d.substring(2);
        else if (d.length() == 11 && d.startsWith("0")) d = d.substring(1);
        return d;
    }

    public static boolean isValidPhone(String p) { return p != null && p.matches("\\d{10}"); }

    /** Splits on commas, semicolons, spaces and newlines; normalizes and de-duplicates (order kept). */
    public static List<String> parsePhones(String raw) {
        Set<String> set = new LinkedHashSet<>();
        if (raw != null) {
            for (String part : raw.split("[,;\\s]+")) {
                String n = normalizePhone(part);
                if (!n.isEmpty()) set.add(n);
            }
        }
        return new ArrayList<>(set);
    }

    private static boolean blank(String s) { return s == null || s.isBlank(); }

    private static String val(Map<String, String> f, String k) {
        String v = f.get(k);
        return v == null ? "" : v.trim();
    }

    private static String failStatus(int retryCount) { return retryCount >= 1 ? "linkfail2" : "linkfail1"; }

    private static String cut(String s, int n) { return s == null ? null : s.substring(0, Math.min(n, s.length())); }

    private List<String> recipients(Map<String, String> f) {
        if ("bulk".equals(f.get("mode"))) return parsePhones(f.get("phones"));
        String n = normalizePhone(f.get("phones"));
        return n.isEmpty() ? new ArrayList<>() : new ArrayList<>(List.of(n));
    }

    // ---------------------------------------------------------------- compose

    public List<String> validate(Map<String, String> f) {
        List<String> e = new ArrayList<>();
        boolean bulk = "bulk".equals(f.get("mode"));
        List<String> phones = recipients(f);
        if (phones.isEmpty()) e.add("Enter at least one recipient mobile number.");
        else if (!bulk && !isValidPhone(phones.get(0))) e.add("Mobile number must be exactly 10 digits.");
        else if (bulk && phones.stream().noneMatch(SmsService::isValidPhone)) e.add("None of the bulk numbers is a valid 10-digit mobile number.");
        if (blank(f.get("header_name"))) e.add("Sender header (DLT header) is required.");
        if (blank(f.get("template_id"))) e.add("DLT template ID is required.");
        if (blank(f.get("message"))) e.add("Message body is required.");
        else if (f.get("message").length() > 1000) e.add("Message body is limited to 1000 characters.");
        limit(e, f, "header_name", "Sender header", 32);
        limit(e, f, "template_id", "Template ID", 64);
        limit(e, f, "conv_name", "Center / convenor", 120);
        limit(e, f, "title", "Title", 200);
        limit(e, f, "date_meet", "Meeting date", 40);
        limit(e, f, "time_meet", "Meeting time", 40);
        limit(e, f, "venue_meet", "Venue", 150);
        String d = f.get("dispatch");
        if (!MODE_NOW.equals(d) && !MODE_QUEUE.equals(d) && !MODE_DRAFT.equals(d)) e.add("Choose a dispatch option.");
        return e;
    }

    private void limit(List<String> e, Map<String, String> f, String key, String label, int max) {
        if (f.get(key) != null && f.get(key).length() > max) e.add(label + " must be at most " + max + " characters.");
    }

    /** Creates the sms_report row (+ sms_bulk rows in one transaction) and optionally delivers immediately. */
    public SmsReport createAndDispatch(Map<String, String> f, String sender) throws SQLException {
        boolean bulk = "bulk".equals(f.get("mode"));
        List<String> phones = recipients(f);
        String dispatch = f.get("dispatch");

        SmsReport r = new SmsReport();
        r.setDateTime(new Timestamp(System.currentTimeMillis()));
        r.setMsgType(bulk ? "bulk" : "single");
        r.setTitle(val(f, "title"));
        r.setMessageBody(f.get("message").trim());
        r.setHeaderName(val(f, "header_name"));
        r.setTemplateId(val(f, "template_id"));
        r.setDateMeet(val(f, "date_meet"));
        r.setTimeMeet(val(f, "time_meet"));
        r.setVenueMeet(val(f, "venue_meet"));
        r.setPhone(bulk ? "BULK (" + phones.size() + " recipients)" : phones.get(0));
        r.setEmpCode(sender);
        r.setConvName(val(f, "conv_name"));
        r.setStatus(MODE_QUEUE.equals(dispatch) ? "inqueue" : "not sent");

        long id;
        try (Connection c = DbConnectionManager.getConnection()) {
            c.setAutoCommit(false);
            try {
                id = reportDao.insert(c, r);
                if (bulk) bulkDao.insertBatch(c, id, phones);
                c.commit();
            } catch (SQLException ex) {
                c.rollback();
                throw ex;
            }
        }
        if (MODE_NOW.equals(dispatch)) deliver(reportDao.findById(id));
        return reportDao.findById(id);
    }

    // ---------------------------------------------------------------- delivery

    private void deliver(SmsReport r) throws SQLException {
        if (r.isBulk()) deliverBulk(r);
        else deliverSingle(r);
    }

    private void deliverSingle(SmsReport r) throws SQLException {
        GatewayClient.Result res = gateway.send(r.getPhone(), r.getMessageBody(), r.getHeaderName(), r.getTemplateId());
        if (res.ok) reportDao.markResult(r.getId(), "sent", null);
        else reportDao.markResult(r.getId(), failStatus(r.getRetryCount()), cut(res.error, 1000));
    }

    /** Sends ONLY to sms_bulk rows with result = 'pending'; already-sent numbers are never contacted again. */
    private void deliverBulk(SmsReport r) throws SQLException {
        List<SmsBulk> pending = bulkDao.findPending(r.getId());
        int failed = 0, invalid = 0;
        String firstError = null;
        try (Connection c = DbConnectionManager.getConnection()) {
            for (SmsBulk b : pending) {
                if (!isValidPhone(b.getPhone())) {
                    bulkDao.markResult(c, b.getSlNo(), "invalid", "Invalid mobile number");
                    invalid++;
                    continue;
                }
                GatewayClient.Result res = gateway.send(b.getPhone(), r.getMessageBody(), r.getHeaderName(), r.getTemplateId());
                if (res.ok) {
                    bulkDao.markResult(c, b.getSlNo(), "sent", null);
                } else {
                    bulkDao.markResult(c, b.getSlNo(), "pending", res.error); // stays pending -> picked up by the next retry
                    failed++;
                    if (firstError == null) firstError = res.error;
                }
            }
        }
        if (failed == 0) {
            reportDao.markResult(r.getId(), "sent", invalid > 0 ? invalid + " invalid number(s) skipped" : null);
        } else {
            reportDao.markResult(r.getId(), failStatus(r.getRetryCount()),
                    cut(failed + " recipient(s) still pending: " + firstError, 1000));
        }
    }

    /** Called by the background worker: delivers messages queued as 'inqueue'. */
    public int processQueue() throws SQLException {
        List<SmsReport> queued = reportDao.findByStatus("inqueue", 100);
        for (SmsReport r : queued) deliver(r);
        return queued.size();
    }

    // ---------------------------------------------------------------- retries

    /** @return resulting status, or null if the message was not eligible (so nothing was changed). */
    private String attemptRetry(long id) throws SQLException {
        SmsReport r = reportDao.findById(id);
        if (r == null || !r.isFailed()) return null;
        if (!reportDao.beginRetry(id)) return null;
        deliver(reportDao.findById(id));
        return reportDao.findById(id).getStatus();
    }

    public String retry(long id) throws SQLException {
        SmsReport r = reportDao.findById(id);
        if (r == null) return "Message #" + id + " was not found.";
        if (!r.isFailed()) return "Message #" + id + " is '" + r.getStatus() + "' and is not eligible for retry - nothing was resent.";
        String result = attemptRetry(id);
        if (result == null) return "Message #" + id + " changed state while retrying - retry skipped.";
        return "Message #" + id + " retried: status is now '" + result + "'.";
    }

    public String retryAllFailed() throws SQLException {
        int tried = 0, sent = 0;
        for (long id : reportDao.findFailedIds()) {
            String result = attemptRetry(id);
            if (result != null) {
                tried++;
                if ("sent".equals(result)) sent++;
            }
        }
        if (tried == 0) return "No failed messages to retry.";
        return "Retried " + tried + " message(s): " + sent + " sent, " + (tried - sent) + " still failing.";
    }

    // ---------------------------------------------------------------- replies

    public boolean logReply(long id, String text) throws SQLException {
        return reportDao.logReply(id, text);
    }

    /** Webhook helper: attaches the reply to the latest outbound message for that phone; returns its id or null. */
    public Long attachReplyByPhone(String phone, String text) throws SQLException {
        Long id = reportDao.findLatestIdByPhone(phone);
        if (id == null) return null;
        return reportDao.logReply(id, text) ? id : null;
    }
}
