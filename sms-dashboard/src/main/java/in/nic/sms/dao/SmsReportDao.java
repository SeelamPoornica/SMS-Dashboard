package in.nic.sms.dao;

import in.nic.sms.dao.db.DataSourceProvider;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import mode.SmsReport;

public class SmsReportDao {

    /** Dashboard filter values. Blank strings and null dates mean "no filter". */
    public static class Filter {
        public LocalDateTime from;
        public LocalDateTime to;
        public String status = "";
        public String center = "";
        public String type = "";
        public String q = "";
        public boolean repliedOnly;
    }

    private static final String RETRYABLE = "'linkfail1','linkfail2','failed','not sent'";
    private static final String FAILED = "'linkfail1','linkfail2','failed'";
    private static final String REQUEUE = "UPDATE sms_report SET "
            + "last_error=LEFT(CONCAT('Re-queued. Previous: ',COALESCE(last_error,'none')),500),"
            + "retry_count=retry_count+1, status='inqueue'";

    /** Builds the WHERE clause. Only fixed SQL is concatenated; every value is a parameter. */
    private String where(Filter f, boolean withStatus, List<Object> args) {
        StringBuilder s = new StringBuilder(" WHERE 1=1");
        if (f.from != null) {
            s.append(" AND date_time >= ?");
            args.add(Timestamp.valueOf(f.from));
        }
        if (f.to != null) {
            s.append(" AND date_time <= ?");
            args.add(Timestamp.valueOf(f.to));
        }
        if (withStatus && !f.status.isEmpty()) {
            if ("replied".equals(f.status)) {
                s.append(" AND replied = 1");
            } else {
                s.append(" AND status = ?");
                args.add(f.status);
            }
        }
        if (f.repliedOnly) s.append(" AND replied = 1");
        if (!f.center.isEmpty()) {
            s.append(" AND (conv_name = ? OR convenor = ?)");
            args.add(f.center);
            args.add(f.center);
        }
        if (!f.type.isEmpty()) {
            s.append(" AND msg_type = ?");
            args.add(f.type);
        }
        if (!f.q.isEmpty()) {
            s.append(" AND (phone LIKE ? OR title LIKE ? OR message LIKE ? OR reply_text LIKE ?)");
            String like = "%" + f.q.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
            for (int i = 0; i < 4; i++) args.add(like);
        }
        return s.toString();
    }

    private static PreparedStatement prepare(Connection c, String sql, List<Object> args) throws SQLException {
        PreparedStatement ps = c.prepareStatement(sql);
        for (int i = 0; i < args.size(); i++) ps.setObject(i + 1, args.get(i));
        return ps;
    }

    public long count(Filter f) {
        List<Object> args = new ArrayList<>();
        String sql = "SELECT COUNT(*) FROM sms_report" + where(f, true, args);
        try (Connection c = DataSourceProvider.get().getConnection();
             PreparedStatement ps = prepare(c, sql, args);
             ResultSet rs = ps.executeQuery()) {
            rs.next();
            return rs.getLong(1);
        } catch (SQLException e) {
            throw new DataAccessException("Count failed", e);
        }
    }

    /** Card counts honour every filter except status, so each card stays clickable. */
    public Map<String, Long> statusCounts(Filter f) {
        Map<String, Long> m = new LinkedHashMap<>();
        for (String k : new String[] {"ALL", "not sent", "inqueue", "sent", "linkfail1", "linkfail2", "failed", "replied"}) {
            m.put(k, 0L);
        }
        List<Object> args = new ArrayList<>();
        String sql = "SELECT status, COUNT(*), SUM(replied) FROM sms_report" + where(f, false, args) + " GROUP BY status";
        try (Connection c = DataSourceProvider.get().getConnection();
             PreparedStatement ps = prepare(c, sql, args);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String status = rs.getString(1);
                long n = rs.getLong(2);
                m.merge("ALL", n, Long::sum);
                m.merge("replied", rs.getLong(3), Long::sum);
                if (!"replied".equals(status)) m.merge(status, n, Long::sum);
            }
            return m;
        } catch (SQLException e) {
            throw new DataAccessException("Status counts failed", e);
        }
    }

    public List<SmsReport> page(Filter f, int limit, long offset) {
        List<Object> args = new ArrayList<>();
        String sql = "SELECT * FROM sms_report" + where(f, true, args)
                + " ORDER BY date_time DESC, id DESC LIMIT ? OFFSET ?";
        args.add(limit);
        args.add(offset);
        List<SmsReport> rows = new ArrayList<>();
        each(sql, args, rows::add);
        return rows;
    }

    public void forEach(Filter f, Consumer<SmsReport> consumer) {
        List<Object> args = new ArrayList<>();
        each("SELECT * FROM sms_report" + where(f, true, args) + " ORDER BY date_time DESC, id DESC", args, consumer);
    }

    private void each(String sql, List<Object> args, Consumer<SmsReport> consumer) {
        try (Connection c = DataSourceProvider.get().getConnection();
             PreparedStatement ps = prepare(c, sql, args);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) consumer.accept(map(rs));
        } catch (SQLException e) {
            throw new DataAccessException("Query failed", e);
        }
    }

    public SmsReport find(long id) {
        List<Object> args = new ArrayList<>();
        args.add(id);
        List<SmsReport> rows = new ArrayList<>();
        each("SELECT * FROM sms_report WHERE id = ?", args, rows::add);
        return rows.isEmpty() ? null : rows.get(0);
    }

    public List<String> centers() {
        return strings("SELECT conv_name FROM sms_report WHERE conv_name <> '' UNION "
                + "SELECT convenor FROM sms_report WHERE convenor <> '' ORDER BY 1");
    }

    public List<String> types() {
        return strings("SELECT DISTINCT msg_type FROM sms_report WHERE msg_type <> '' ORDER BY 1");
    }

    private List<String> strings(String sql) {
        try (Connection c = DataSourceProvider.get().getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<String> out = new ArrayList<>();
            while (rs.next()) out.add(rs.getString(1));
            return out;
        } catch (SQLException e) {
            throw new DataAccessException("Lookup failed", e);
        }
    }

    /** Inserts all rows (and their sms_bulk rows) in one transaction and returns the new ids. */
    public List<Long> insert(List<SmsReport> rows, boolean bulk) {
        String sql = "INSERT INTO sms_report (date_time,msg_type,title,date_meet,time_meet,venue_meet,phone,emp_code,"
                + "status,convenor,title_label,conv_name,message,header_name,template_id) "
                + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";
        try (Connection c = DataSourceProvider.get().getConnection()) {
            c.setAutoCommit(false);
            try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                List<Long> ids = new ArrayList<>();
                SmsBulkDao bulkDao = new SmsBulkDao();
                for (SmsReport r : rows) {
                    Object[] v = {Timestamp.valueOf(r.getDateTime()), r.getMsgType(), r.getTitle(), r.getDateMeet(),
                            r.getTimeMeet(), r.getVenueMeet(), r.getPhone(), r.getEmpCode(), r.getStatus(),
                            r.getConvenor(), r.getTitleLabel(), r.getConvName(), r.getMessage(),
                            r.getHeaderName(), r.getTemplateId()};
                    for (int i = 0; i < v.length; i++) ps.setObject(i + 1, v[i]);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        keys.next();
                        ids.add(keys.getLong(1));
                    }
                    if (bulk) bulkDao.insert(c, ids.get(ids.size() - 1), r.getPhone());
                }
                c.commit();
                return ids;
            } catch (SQLException e) {
                c.rollback();
                throw e;
            } finally {
                c.setAutoCommit(true);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Insert failed", e);
        }
    }

    public boolean requeue(long id) {
        return update(REQUEUE + " WHERE id=? AND claimed_at IS NULL AND status IN (" + RETRYABLE + ")", id) == 1;
    }

    public int requeueAllFailed(Filter f) {
        List<Object> args = new ArrayList<>();
        String sql = REQUEUE + where(f, true, args) + " AND claimed_at IS NULL AND status IN (" + FAILED + ")";
        return update(sql, args.toArray());
    }

    public boolean recordReply(long id, String text) {
        return update("UPDATE sms_report SET reply_text=?, replied=1, replied_at=?, status='replied' "
                + "WHERE id=? AND status IN ('sent','replied')",
                text, Timestamp.valueOf(LocalDateTime.now()), id) == 1;
    }

    public List<Long> dueIds(int maxAutoRetries, int delaySeconds, int limit) {
        String sql = "SELECT id FROM sms_report WHERE claimed_at IS NULL AND (status='inqueue' OR "
                + "(status='linkfail1' AND retry_count < ? AND updated_at <= NOW() - INTERVAL ? SECOND)) "
                + "ORDER BY id LIMIT ?";
        List<Object> args = new ArrayList<>();
        args.add(maxAutoRetries);
        args.add(delaySeconds);
        args.add(limit);
        try (Connection c = DataSourceProvider.get().getConnection();
             PreparedStatement ps = prepare(c, sql, args);
             ResultSet rs = ps.executeQuery()) {
            List<Long> ids = new ArrayList<>();
            while (rs.next()) ids.add(rs.getLong(1));
            return ids;
        } catch (SQLException e) {
            throw new DataAccessException("Queue lookup failed", e);
        }
    }

    /** Atomic: only one thread can claim a row, so it is never sent twice at once. */
    public boolean claim(long id) {
        return update("UPDATE sms_report SET retry_count=retry_count+IF(status='linkfail1',1,0), status='inqueue', "
                + "claimed_at=NOW() WHERE id=? AND claimed_at IS NULL AND status IN ('inqueue','linkfail1')", id) == 1;
    }

    public void complete(long id, String status, String error) {
        update("UPDATE sms_report SET status=?, last_error=?, claimed_at=NULL WHERE id=?", status, error, id);
    }

    /** Rows left claimed by a crash: outcome unknown, so never resend them automatically. */
    public int releaseStale() {
        return update("UPDATE sms_report SET status='linkfail2', claimed_at=NULL, "
                + "last_error='Send interrupted. Check delivery before retrying.' "
                + "WHERE claimed_at < NOW() - INTERVAL 5 MINUTE");
    }

    private int update(String sql, Object... args) {
        try (Connection c = DataSourceProvider.get().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) ps.setObject(i + 1, args[i]);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Update failed", e);
        }
    }

    private static LocalDateTime time(ResultSet rs, String col) throws SQLException {
        Timestamp t = rs.getTimestamp(col);
        return t == null ? null : t.toLocalDateTime();
    }

    private static SmsReport map(ResultSet rs) throws SQLException {
        SmsReport r = new SmsReport();
        r.setId(rs.getLong("id"));
        r.setDateTime(time(rs, "date_time"));
        r.setMsgType(rs.getString("msg_type"));
        r.setTitle(rs.getString("title"));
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
        r.setMessage(rs.getString("message"));
        r.setHeaderName(rs.getString("header_name"));
        r.setTemplateId(rs.getString("template_id"));
        r.setReplied(rs.getBoolean("replied"));
        r.setReplyText(rs.getString("reply_text"));
        r.setRepliedAt(time(rs, "replied_at"));
        return r;
    }
}
