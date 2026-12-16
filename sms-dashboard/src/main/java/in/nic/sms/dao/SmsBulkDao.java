package in.nic.sms.dao;

import in.nic.sms.dao.db.DataSourceProvider;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class SmsBulkDao {

    /** Runs inside the caller's transaction. */
    void insert(Connection c, long reportId, String phone) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("INSERT INTO sms_bulk (report_id, phone) VALUES (?,?)")) {
            ps.setLong(1, reportId);
            ps.setString(2, phone);
            ps.executeUpdate();
        }
    }

    /** No-op for single messages, which have no sms_bulk row. */
    public void recordResult(long reportId, boolean sent, String error) {
        String sql = "UPDATE sms_bulk SET result=?, last_error=LEFT(?,255), sent_at=IF(?,NOW(),NULL) WHERE report_id=?";
        try (Connection c = DataSourceProvider.get().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, sent ? "sent" : "failed");
            ps.setString(2, error);
            ps.setBoolean(3, sent);
            ps.setLong(4, reportId);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Bulk result update failed", e);
        }
    }
}
