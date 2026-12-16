package in.nic.sms.dao;

import in.nic.sms.dao.db.DataSourceProvider;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import mode.User;

public class UserDao {
    private static final int ITERATIONS = 120000;

    static String hash(String password) {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        return "pbkdf2$" + ITERATIONS + "$" + Base64.getEncoder().encodeToString(salt) + "$"
                + Base64.getEncoder().encodeToString(derive(password, salt, ITERATIONS));
    }

    static boolean matches(String password, String stored) {
        String[] p = stored.split("\\$");
        if (p.length != 4) return false;
        byte[] actual = derive(password, Base64.getDecoder().decode(p[2]), Integer.parseInt(p[1]));
        return MessageDigest.isEqual(actual, Base64.getDecoder().decode(p[3]));
    }

    private static byte[] derive(String password, byte[] salt, int iterations) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterations, 256);
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Password hashing unavailable", e);
        }
    }

    /** Returns the user when the password is right and the account is active, else null. */
    public User authenticate(String username, String password) {
        try (Connection c = DataSourceProvider.get().getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM ws_login WHERE username=?")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next() || !matches(password, rs.getString("pwd"))) return null;
                User u = map(rs);
                return u.isActive() ? u : null;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Login failed", e);
        }
    }

    public User find(String username) {
        try (Connection c = DataSourceProvider.get().getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM ws_login WHERE username=?")) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? map(rs) : null;
            }
        } catch (SQLException e) {
            throw new DataAccessException("User lookup failed", e);
        }
    }

    public List<User> list() {
        try (Connection c = DataSourceProvider.get().getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM ws_login ORDER BY username");
             ResultSet rs = ps.executeQuery()) {
            List<User> out = new ArrayList<>();
            while (rs.next()) out.add(map(rs));
            return out;
        } catch (SQLException e) {
            throw new DataAccessException("User list failed", e);
        }
    }

    public void create(String username, String password, String phone, String role, String header, String templateId) { 
    	update("INSERT INTO ws_login (username,pwd,phone,application,header_name,template_id) VALUES (?,?,?,?,?,?)", username, hash(password), phone, role, header, templateId);
    }

    public void resetPassword(String username, String password) {
        update("UPDATE ws_login SET pwd=? WHERE username=?", hash(password), username);
    }

    public void delete(String username) {
        update("DELETE FROM ws_login WHERE username=?", username);
    }

    private void update(String sql, Object... args) {
        try (Connection c = DataSourceProvider.get().getConnection();
             PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) ps.setObject(i + 1, args[i]);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("User update failed", e);
        }
    }

    private static User map(ResultSet rs) throws SQLException { 
    	User u = new User(); 
    	u.setUsername(rs.getString("username")); 
    	u.setPhone(rs.getString("phone")); 
    	u.setApplication(rs.getString("application"));
    	u.setStatus(rs.getString("status")); 
    	u.setHeaderName(rs.getString("header_name")); 
    	u.setTemplateId(rs.getString("template_id")); 
    	return u; 
    	}
}
