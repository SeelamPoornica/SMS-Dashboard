package com.sms.dashboard.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import com.sms.dashboard.model.DltTemplate;
import com.sms.dashboard.util.DbConnectionManager;

public class DltTemplateDao {
    private static final String COLS = "id, name, header_name, template_id, body, active";

    private DltTemplate map(ResultSet rs) throws SQLException {
        DltTemplate t = new DltTemplate();
        t.setId(rs.getLong("id"));
        t.setName(rs.getString("name"));
        t.setHeaderName(rs.getString("header_name"));
        t.setTemplateId(rs.getString("template_id"));
        t.setBody(rs.getString("body"));
        t.setActive(rs.getInt("active") == 1);
        return t;
    }

    private List<DltTemplate> list(String where) throws SQLException {
        List<DltTemplate> out = new ArrayList<>();
        try (Connection c = DbConnectionManager.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT " + COLS + " FROM dlt_template" + where + " ORDER BY name");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) out.add(map(rs));
        }
        return out;
    }

    public List<DltTemplate> findAll() throws SQLException { return list(""); }

    public List<DltTemplate> findActive() throws SQLException { return list(" WHERE active = 1"); }

    public long create(DltTemplate t) throws SQLException {
        String sql = "INSERT INTO dlt_template (name, header_name, template_id, body, active) VALUES (?,?,?,?,?)";
        try (Connection c = DbConnectionManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql, java.sql.Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, t.getName());
            ps.setString(2, t.getHeaderName());
            ps.setString(3, t.getTemplateId());
            ps.setString(4, t.getBody());
            ps.setInt(5, t.isActive() ? 1 : 0);
            ps.executeUpdate();
            try (ResultSet k = ps.getGeneratedKeys()) {
                return k.next() ? k.getLong(1) : 0;
            }
        }
    }

    public boolean setActive(long id, boolean active) throws SQLException {
        try (Connection c = DbConnectionManager.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE dlt_template SET active = ? WHERE id = ?")) {
            ps.setInt(1, active ? 1 : 0);
            ps.setLong(2, id);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean delete(long id) throws SQLException {
        try (Connection c = DbConnectionManager.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM dlt_template WHERE id = ?")) {
            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        }
    }
}
