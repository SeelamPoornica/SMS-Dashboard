package com.sms.dashboard.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.sms.dashboard.model.SmsReport;
import com.sms.dashboard.util.DbConnectionManager;

public class SmsReportDao {

    public static final List<String> LIFECYCLE = List.of("not sent", "inqueue", "sent", "linkfail1", "linkfail2", "replied");

    /** Dashboard filter; null/blank fields are ignored. */
    public static class Filter {
        public Timestamp fromTime, toTime;
        public String status, center, reply, q;
    }

    private static final String COLS = "id, date_time, msg_type, title, message_body, header_name, template_id, date_meet, time_meet, "
            + "venue_meet, phone, emp_code, status, retry_count, last_error, convenor, title_label, conv_name, replied, reply_text, replied_at, updated_at";

    private static boolean has(String s) { return s != null && !s.isBlank(); }

    /** Builds the WHERE clause with ? placeholders only; values are collected in p. */
    private String where(Filter f, boolean withStatus, List<Object> p) {
        StringBuilder sb = new StringBuilder(" WHERE 1=1");
        if (f.fromTime != null) { sb.append(" AND date_time >= ?"); p.add(f.fromTime); }
        if (f.toTime != null) { sb.append(" AND date_time <= ?"); p.add(f.toTime); }
        if (withStatus && has(f.status) && !"ALL".equalsIgnoreCase(f.status)) { sb.append(" AND status = ?"); p.add(f.status); }
        if (has(f.center)) { sb.append(" AND conv_name = ?"); p.add(f.center); }
        if ("replied".equalsIgnoreCase(f.reply)) sb.append(" AND replied = 1");
        else if ("unreplied".equalsIgnoreCase(f.reply)) sb.append(" AND replied = 0");
        if (has(f.q)) {
            String like = "%" + f.q.trim().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
            sb.append(" AND (phone LIKE ? OR title LIKE ? OR message_body LIKE ? OR reply_text LIKE ?)");
            for (int i = 0; i < 4; i++) p.add(like);
        }
        return sb.toString();
    }

    private void bind(PreparedStatement ps, List<Object> p) throws SQLException {
        for (int i = 0; i < p.size(); i++) {
            Object o = p.get(i);
            if (o instanceof Timestamp) ps.setTimestamp(i + 1, (Timestamp) o);
            else ps.setString(i + 1, String.valueOf(o));
        }
    }

    private SmsReport map(ResultSet rs) throws SQLException {
        SmsReport r = new SmsReport();
        r.setId(rs.getLong("id"));
        r.setDateTime(rs.getTimestamp("date_time"));
        r.setMsgType(rs.getString("msg_type"));
        r.setTitle(rs.getString("title"));
        r.setMessageBody(rs.getString("message_body"));
        r.setHeaderName(rs.getString("header_name"));
        r.setTemplateId(rs.getString("template_id"));
        r.setDateMeet(rs.getString("date_meet"));
        r.setTimeMeet(rs.getString("time_meet"));
        r.setVenueMeet(rs.getString("venue_meet"));
        r.setPhone(rs.getString("phone"));
        r.setEmpCode(rs.getString("emp_code"));
        r.setStatus(rs.getString("status"));
        r.setRetryCount(rs.getInt("retry_count"));
        r.setLastError(rs.getString("last_error"));
        r.setConvenor(rs.getString("convenor"));
        r.setTitleLabel(rs.getString("title_label"));
        r.setConvName(rs.getString("conv_name"));
        r.setReplied(rs.getInt("replied") == 1);
        r.setReplyText(rs.getString("reply_text"));
        r.setRepliedAt(rs.getTimestamp("replied_at"));
        r.setUpdatedAt(rs.getTimestamp("updated_at"));
        return r;
    }

    public List<SmsReport> search(Filter f, int limit, int offset) throws SQLException {
        List<Object> p = new ArrayList<>();
        String sql = "SELECT " + COLS + " FROM sms_report" + where(f, true, p) + " ORDER BY date_time DESC, id DESC LIMIT ? OFFSET ?";
        List<SmsReport> out = new ArrayList<>();
        try (Connection c = DbConnectionManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, p);
            ps.setInt(p.size() + 1, limit);
            ps.setInt(p.size() + 2, offset);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(map(rs));
            }
        }
        return out;
    }

    public int count(Filter f) throws SQLException {
        List<Object> p = new ArrayList<>();
        String sql = "SELECT COUNT(*) FROM sms_report" + where(f, true, p);
        try (Connection c = DbConnectionManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, p);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    /** Counts per status honouring every filter except status itself (so the strip stays useful while a status is selected). */
    public Map<String, Integer> statusCounts(Filter f) throws SQLException {
        Map<String, Integer> out = new LinkedHashMap<>();
        for (String s : LIFECYCLE) out.put(s, 0);
        List<Object> p = new ArrayList<>();
        String sql = "SELECT status, COUNT(*) AS n FROM sms_report" + where(f, false, p) + " GROUP BY status";
        try (Connection c = DbConnectionManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            bind(ps, p);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.put(rs.getString("status"), rs.getInt("n"));
            }
        }
        return out;
    }

    public List<String> distinctCenters() throws SQLException {
        List<String> out = new ArrayList<>();
        try (Connection c = DbConnectionManager.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT DISTINCT conv_name FROM sms_report WHERE conv_name IS NOT NULL AND conv_name <> '' ORDER BY conv_name");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) out.add(rs.getString(1));
        }
        return out;
    }

    public SmsReport findById(long id) throws SQLException {
        try (Connection c = DbConnectionManager.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT " + COLS + " FROM sms_report WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public List<SmsReport> findByStatus(String status, int limit) throws SQLException {
        List<SmsReport> out = new ArrayList<>();
        try (Connection c = DbConnectionManager.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT " + COLS + " FROM sms_report WHERE status = ? ORDER BY date_time, id LIMIT ?")) {
            ps.setString(1, status);
            ps.setInt(2, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(map(rs));
            }
        }
        return out;
    }

    public List<Long> findFailedIds() throws SQLException {
        List<Long> out = new ArrayList<>();
        String sql = "SELECT id FROM sms_report WHERE status IN (?,?,?,?) ORDER BY id";
        try (Connection c = DbConnectionManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < 4; i++) ps.setString(i + 1, SmsReport.FAILED_STATUSES.get(i));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(rs.getLong(1));
            }
        }
        return out;
    }

    /** Inserts inside the caller's transaction and returns the generated id. */
    public long insert(Connection c, SmsReport r) throws SQLException {
        String sql = "INSERT INTO sms_report (date_time, msg_type, title, message_body, header_name, template_id, date_meet, time_meet, venue_meet, "
                + "phone, emp_code, status, retry_count, last_error, convenor, title_label, conv_name) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            int i = 1;
            ps.setTimestamp(i++, r.getDateTime() != null ? r.getDateTime() : new Timestamp(System.currentTimeMillis()));
            ps.setString(i++, r.getMsgType());
            ps.setString(i++, r.getTitle());
            ps.setString(i++, r.getMessageBody());
            ps.setString(i++, r.getHeaderName());
            ps.setString(i++, r.getTemplateId());
            ps.setString(i++, r.getDateMeet());
            ps.setString(i++, r.getTimeMeet());
            ps.setString(i++, r.getVenueMeet());
            ps.setString(i++, r.getPhone());
            ps.setString(i++, r.getEmpCode());
            ps.setString(i++, r.getStatus() == null ? "not sent" : r.getStatus());
            ps.setInt(i++, r.getRetryCount());
            ps.setString(i++, r.getLastError());
            ps.setString(i++, r.getConvenor());
            ps.setString(i++, r.getTitleLabel());
            ps.setString(i, r.getConvName());
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) {
                if (k.next()) return k.getLong(1);
            }
        }
        throw new SQLException("No generated key returned for sms_report insert");
    }

    public void markResult(long id, String status, String lastError) throws SQLException {
        try (Connection c = DbConnectionManager.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE sms_report SET status = ?, last_error = ? WHERE id = ?")) {
            ps.setString(1, status);
            ps.setString(2, lastError);
            ps.setLong(3, id);
            ps.executeUpdate();
        }
    }

    /**
     * Idempotency guard: increments retry_count ONLY if the row is still in a failed/unsent state.
     * Rows already 'sent', 'inqueue' or 'replied' are never touched.
     */
    public boolean beginRetry(long id) throws SQLException {
        String sql = "UPDATE sms_report SET retry_count = retry_count + 1 WHERE id = ? AND status IN (?,?,?,?)";
        try (Connection c = DbConnectionManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, id);
            for (int i = 0; i < 4; i++) ps.setString(i + 2, SmsReport.FAILED_STATUSES.get(i));
            return ps.executeUpdate() > 0;
        }
    }

    public boolean logReply(long id, String replyText) throws SQLException {
        String sql = "UPDATE sms_report SET replied = 1, reply_text = ?, replied_at = NOW(), status = 'replied' WHERE id = ?";
        try (Connection c = DbConnectionManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, replyText);
            ps.setLong(2, id);
            return ps.executeUpdate() > 0;
        }
    }

    /** Latest outbound report for a phone - either the single recipient or a member of a bulk dispatch. */
    public Long findLatestIdByPhone(String phone) throws SQLException {
        String sql = "SELECT id FROM sms_report WHERE phone = ? OR id IN (SELECT report_id FROM sms_bulk WHERE phone = ?) "
                + "ORDER BY date_time DESC, id DESC LIMIT 1";
        try (Connection c = DbConnectionManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, phone);
            ps.setString(2, phone);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : null;
            }
        }
    }
}
