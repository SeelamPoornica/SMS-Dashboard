package in.nic.sms.web;

import in.nic.sms.dao.UserDao;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

public class UserAdminServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final UserDao users = new UserDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        req.setAttribute("users", users.list());
        Web.view(req, res, "users");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        String action = Web.param(req, "action", 20);
        String name = Web.param(req, "username", 50);
        String password = req.getParameter("password") == null ? "" : req.getParameter("password");
        String message;
        String phone = Web.param(req, "phone", 25); 

        if ("delete".equals(action)) {
            if (name.equalsIgnoreCase(Web.user(req).getUsername())) {
                message = "You cannot delete your own account.";
            } else {
                users.delete(name);
                message = "User deleted.";
            }
        } else if (password.length() < 8) {
            message = "Use a password of at least 8 characters.";
        } else if ("reset".equals(action)) {
            users.resetPassword(name, password);
            message = "Password reset for " + name + ".";
        } else if (!name.matches("[A-Za-z0-9._-]{3,50}")) {
            message = "Usernames are 3 to 50 letters, digits, dots, dashes or underscores.";
        } else if (users.find(name) != null) {
            message = "That username is already taken.";
        } else {
        	users.create(name, password, phone, "admin".equals(req.getParameter("role")) ? "admin" : "user", Web.param(req, "headerName", 32), Web.param(req, "templateId", 64));
            message = "User created.";
        }
        Web.redirect(req, res, "/admin/users", message);
    }
}
