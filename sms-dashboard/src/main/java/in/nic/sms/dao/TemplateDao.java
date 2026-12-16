package in.nic.sms.dao;

import in.nic.sms.dao.db.DataSourceProvider;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import mode.Template;

public class TemplateDao {

    public List<Template> list(boolean activeOnly) {
        String sql = "SELECT * FROM dlt_template" + (activeOnly ? " WHERE active=1" : "") + " ORDER BY name";
        try (Connection c = DataSourceProvider.get().getConnection();
             PreparedStatement ps = c.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<Template> out = new ArrayList<>();
            while (rs.next()) {
                Template t = new Template();
                t.setId(rs.getLong("id"));
                t.setName(rs.getString("name"));
                t.setHeaderName(rs.getString("header_name"));
                t.setTemplateId(rs.getString("template_id"));
                t.setBody(rs.getString("body"));
                t.setActive(rs.getBoolean("active"));
                out.add(t);
            }
            return out;
        } catch (SQLException e) {
            throw new DataAccessException("Template list failed", e);
        }
    }

    public void create(String name, String header, String templateId, String body) {
        update("INSERT INTO dlt_template (name,header_name,template_id,body) VALUES (?,?,?,?)",
                name, header, templateId, body);
    }

    public void toggle(long id) {
        update("UPDATE dlt_template SET active=1-active WHERE id=?", id);
    }

    public void delete(long id) {
        update("DELETE FROM dlt_template WHERE id=?", id);
    }

    private void update(String sql, Object... args) {
        try (Connection c = DataSourceProvider.get().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) ps.setObject(i + 1, args[i]);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Template update failed", e);
        }
    }
}
