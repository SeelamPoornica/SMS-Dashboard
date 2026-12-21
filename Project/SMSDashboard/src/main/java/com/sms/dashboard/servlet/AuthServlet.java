package com.sms.dashboard.servlet;

import java.io.IOException;
import java.sql.SQLException;

import com.sms.dashboard.dao.UserDao;
import com.sms.dashboard.model.User;
import com.sms.dashboard.util.CsrfUtil;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@WebServlet({"/login", "/logout"})
public class AuthServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final transient UserDao userDao = new UserDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession s = req.getSession(false);
        boolean loggedIn = s != null && s.getAttribute("user") != null;
        if ("/logout".equals(req.getServletPath())) { // logging out needs a POST with the CSRF token
            resp.sendRedirect(req.getContextPath() + (loggedIn ? "/dashboard" : "/login"));
            return;
        }
        if (loggedIn) {
            resp.sendRedirect(req.getContextPath() + "/dashboard");
            return;
        }
        if (s != null && s.getAttribute("loginMessage") != null) {
            req.setAttribute("error", s.getAttribute("loginMessage"));
            s.removeAttribute("loginMessage");
        }
        req.getRequestDispatcher("/WEB-INF/jsp/login.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if ("/logout".equals(req.getServletPath())) {
            HttpSession s = req.getSession(false);
            if (s != null) s.invalidate();
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }
        String username = req.getParameter("username") == null ? "" : req.getParameter("username").trim();
        String pwd = req.getParameter("pwd") == null ? "" : req.getParameter("pwd");
        try {
            User user = username.isEmpty() || pwd.isEmpty() ? null : userDao.authenticate(username, pwd);
            if (user == null) {
                req.setAttribute("error", "Invalid username or password, or the account is disabled.");
                req.setAttribute("username", username);
                req.getRequestDispatcher("/WEB-INF/jsp/login.jsp").forward(req, resp);
                return;
            }
            HttpSession session = req.getSession(true);
            req.changeSessionId(); // prevent session fixation
            session.setMaxInactiveInterval(30 * 60);
            session.setAttribute("user", user);
            session.setAttribute(CsrfUtil.SESSION_KEY, CsrfUtil.newToken()); // new token for the new session id
            resp.sendRedirect(req.getContextPath() + "/dashboard");
        } catch (SQLException e) {
            throw new ServletException("Login failed: database error", e);
        }
    }
}
