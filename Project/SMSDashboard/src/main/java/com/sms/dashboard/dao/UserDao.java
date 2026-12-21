package com.sms.dashboard.dao;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.ArrayList;
import java.util.List;

import com.sms.dashboard.model.User;
import com.sms.dashboard.util.DbConnectionManager;
import com.sms.dashboard.util.PasswordUtil;

public class UserDao {
    private static final String COLS = "username, phone, conv_name, application, status, header_name, template_id";

    private User map(ResultSet rs) throws SQLException {
        User u = new User();
        u.setUsername(rs.getString("username"));
        u.setPhone(rs.getString("phone"));
        u.setConvName(rs.getString("conv_name"));
        u.setApplication(rs.getString("application"));
        u.setStatus(rs.getString("status"));
        u.setHeaderName(rs.getString("header_name"));
        u.setTemplateId(rs.getString("template_id"));
        return u; // password is deliberately never loaded into the model
    }

    /**
     * Returns the active user when the password matches its stored PBKDF2 hash, otherwise null.
     * The hash is read only here and never placed in the returned object.
     */
    public User authenticate(String username, String pwd) throws SQLException {
        String sql = "SELECT " + COLS + ", pwd FROM ws_login WHERE username = ? AND status = 'Y'";
        try (Connection c = DbConnectionManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return PasswordUtil.verify(pwd, rs.getString("pwd")) ? map(rs) : null;
            }
        }
        PasswordUtil.verifyDummy(pwd); // unknown user: spend the same time as a real check
        return null;
    }

    /** Active (status = 'Y') user by name, or null. Used by AuthFilter on every request. */
    public User findActive(String username) throws SQLException {
        try (Connection c = DbConnectionManager.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT " + COLS + " FROM ws_login WHERE username = ? AND status = 'Y'")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    public List<User> findAll() throws SQLException {
        List<User> out = new ArrayList<>();
        try (Connection c = DbConnectionManager.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT " + COLS + " FROM ws_login ORDER BY username");
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) out.add(map(rs));
        }
        return out;
    }

    public User find(String username) throws SQLException {
        try (Connection c = DbConnectionManager.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT " + COLS + " FROM ws_login WHERE username = ?")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        }
    }

    /** Stores the PBKDF2 hash of pwd. @return false if the username already exists. */
    public boolean create(User u, String pwd) throws SQLException {
        String sql = "INSERT INTO ws_login (username, pwd, phone, conv_name, application, status, header_name, template_id) VALUES (?,?,?,?,?,?,?,?)";
        try (Connection c = DbConnectionManager.getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, u.getUsername());
            ps.setString(2, PasswordUtil.hash(pwd));
            ps.setString(3, u.getPhone());
            ps.setString(4, u.getConvName());
            ps.setString(5, u.getApplication());
            ps.setString(6, u.getStatus() == null ? "Y" : u.getStatus());
            ps.setString(7, u.getHeaderName());
            ps.setString(8, u.getTemplateId());
            ps.executeUpdate();
            return true;
        } catch (SQLIntegrityConstraintViolationException dup) {
            return false;
        }
    }

    public boolean resetPassword(String username, String pwd) throws SQLException {
        try (Connection c = DbConnectionManager.getConnection();
             PreparedStatement ps = c.prepareStatement("UPDATE ws_login SET pwd = ? WHERE username = ?")) {
            ps.setString(1, PasswordUtil.hash(pwd));
            ps.setString(2, username);
            return ps.executeUpdate() > 0;
        }
    }

    public boolean delete(String username) throws SQLException {
        try (Connection c = DbConnectionManager.getConnection();
             PreparedStatement ps = c.prepareStatement("DELETE FROM ws_login WHERE username = ?")) {
            ps.setString(1, username);
            return ps.executeUpdate() > 0;
        }
    }
}
