package in.nic.sms.web;

import in.nic.sms.dao.UserDao;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import mode.User;

public class LoginServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final UserDao users = new UserDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        Web.view(req, res, "login");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        String password = req.getParameter("password");
        User user = users.authenticate(Web.param(req, "username", 50), password == null ? "" : password);
        if (user == null) {
            req.setAttribute("error", "Wrong username or password, or the account is disabled.");
            Web.view(req, res, "login");
            return;
        }
        req.changeSessionId();
        req.getSession().setAttribute("username", user.getUsername());
        res.sendRedirect(req.getContextPath() + "/dashboard");
    }
}
