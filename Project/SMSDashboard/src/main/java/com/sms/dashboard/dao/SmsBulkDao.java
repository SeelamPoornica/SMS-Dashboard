package com.sms.dashboard.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.sms.dashboard.model.SmsBulk;
import com.sms.dashboard.util.DbConnectionManager;

public class SmsBulkDao {

    private SmsBulk map(ResultSet rs) throws SQLException {
        SmsBulk b = new SmsBulk();
        b.setSlNo(rs.getLong("sl_no"));
        b.setReportId(rs.getLong("report_id"));
        b.setPhone(rs.getString("phone"));
        b.setResult(rs.getString("result"));
        b.setLastError(rs.getString("last_error"));
        b.setSentAt(rs.getTimestamp("sent_at"));
        return b;
    }

    /** Inserts all recipients as 'pending' using the caller's transaction. */
    public void insertBatch(Connection c, long reportId, Collection<String> phones) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO sms_bulk (report_id, phone, result) VALUES (?,?, 'pending')")) {
            for (String p : phones) {
                ps.setLong(1, reportId);
                ps.setString(2, p);
                ps.addBatch();
            }
            ps.executeBatch();
        }
    }

    /** Only rows still 'pending' - this is what makes bulk retries duplicate-free. */
    public List<SmsBulk> findPending(long reportId) throws SQLException {
        List<SmsBulk> out = new ArrayList<>();
        try (Connection c = DbConnectionManager.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "SELECT sl_no, report_id, phone, result, last_error, sent_at FROM sms_bulk WHERE report_id = ? AND result = 'pending' ORDER BY sl_no")) {
            ps.setLong(1, reportId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(map(rs));
            }
        }
        return out;
    }

    public List<String> findPhones(long reportId) throws SQLException {
        List<String> out = new ArrayList<>();
        try (Connection c = DbConnectionManager.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT phone FROM sms_bulk WHERE report_id = ? ORDER BY sl_no")) {
            ps.setLong(1, reportId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) out.add(rs.getString(1));
            }
        }
        return out;
    }

    /** Sets result ('sent'/'invalid'/'pending') and error; sent_at is stamped only when result = 'sent'. */
    public void markResult(Connection c, long slNo, String result, String error) throws SQLException {
        String sql = "UPDATE sms_bulk SET result = ?, last_error = ?, sent_at = CASE WHEN ? = 'sent' THEN NOW() ELSE sent_at END WHERE sl_no = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, result);
            ps.setString(2, error == null ? null : error.substring(0, Math.min(255, error.length())));
            ps.setString(3, result);
            ps.setLong(4, slNo);
            ps.executeUpdate();
        }
    }

    /** e.g. "2 sent · 3 pending" per report id, for the dashboard table. */
    public Map<Long, String> summaries(Collection<Long> ids) throws SQLException {
        Map<Long, String> out = new HashMap<>();
        if (ids.isEmpty()) return out;
        StringBuilder in = new StringBuilder();
        for (int i = 0; i < ids.size(); i++) in.append(i == 0 ? "?" : ",?");
        String sql = "SELECT report_id, result, COUNT(*) AS n FROM sms_bulk WHERE report_id IN (" + in
                + ") GROUP BY report_id, result ORDER BY report_id, result";
        try (Connection c = DbConnectionManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            int i = 1;
            for (Long id : ids) ps.setLong(i++, id);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    long rid = rs.getLong("report_id");
                    String part = rs.getInt("n") + " " + rs.getString("result");
                    out.merge(rid, part, (a, b) -> a + " · " + b);
                }
            }
        }
        return out;
    }
}
