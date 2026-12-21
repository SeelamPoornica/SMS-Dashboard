package com.sms.dashboard.servlet;

import java.io.IOException;
import java.sql.SQLException;

import com.sms.dashboard.dao.DltTemplateDao;
import com.sms.dashboard.dao.UserDao;
import com.sms.dashboard.model.DltTemplate;
import com.sms.dashboard.model.User;
import com.sms.dashboard.service.SmsService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/** Administrator pages: /templates (DLT templates) and /users (accounts). Access is also enforced by AuthFilter. */
@WebServlet({"/templates", "/users"})
public class AdminServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final transient DltTemplateDao templateDao = new DltTemplateDao();
    private final transient UserDao userDao = new UserDao();

    private static String p(HttpServletRequest r, String k) { return r.getParameter(k) == null ? "" : r.getParameter(k).trim(); }

    private static boolean isAdmin(HttpServletRequest req) {
        HttpSession s = req.getSession(false);
        User u = s == null ? null : (User) s.getAttribute("user");
        return u != null && u.isAdmin();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (!isAdmin(req)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        try {
            if ("/templates".equals(req.getServletPath())) {
                req.setAttribute("templates", templateDao.findAll());
                req.getRequestDispatcher("/WEB-INF/jsp/templates.jsp").forward(req, resp);
            } else {
                req.setAttribute("users", userDao.findAll());
                req.setAttribute("templates", templateDao.findActive());
                req.getRequestDispatcher("/WEB-INF/jsp/users.jsp").forward(req, resp);
            }
        } catch (SQLException e) {
            throw new ServletException("Admin query failed", e);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (!isAdmin(req)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        String path = req.getServletPath();
        HttpSession session = req.getSession();
        try {
            String error = "/templates".equals(path) ? handleTemplates(req, session) : handleUsers(req, session);
            if (error != null) session.setAttribute("flashError", error);
        } catch (NumberFormatException e) {
            session.setAttribute("flashError", "Invalid id.");
        } catch (SQLException e) {
            throw new ServletException("Admin action failed", e);
        }
        resp.sendRedirect(req.getContextPath() + path);
    }

    /** @return an error message, or null on success (a flash message is set on the session). */
    private String handleTemplates(HttpServletRequest req, HttpSession session) throws SQLException {
        switch (p(req, "action")) {
            case "create": {
                DltTemplate t = new DltTemplate();
                t.setName(p(req, "name"));
                t.setHeaderName(p(req, "header_name"));
                t.setTemplateId(p(req, "template_id"));
                t.setBody(p(req, "body"));
                t.setActive(req.getParameter("active") != null);
                if (t.getName().isEmpty() || t.getHeaderName().isEmpty() || t.getTemplateId().isEmpty())
                    return "Name, header and template ID are required.";
                if (t.getName().length() > 120 || t.getHeaderName().length() > 32 || t.getTemplateId().length() > 64)
                    return "Name max 120, header max 32, template ID max 64 characters.";
                templateDao.create(t);
                session.setAttribute("flash", "Template '" + t.getName() + "' created.");
                return null;
            }
            case "toggle": {
                boolean makeActive = "1".equals(p(req, "active"));
                templateDao.setActive(Long.parseLong(p(req, "id")), makeActive);
                session.setAttribute("flash", "Template " + (makeActive ? "activated." : "deactivated."));
                return null;
            }
            case "delete":
                templateDao.delete(Long.parseLong(p(req, "id")));
                session.setAttribute("flash", "Template deleted.");
                return null;
            default:
                return "Unknown action.";
        }
    }

    private String handleUsers(HttpServletRequest req, HttpSession session) throws SQLException {
        User me = (User) session.getAttribute("user");
        switch (p(req, "action")) {
            case "create": {
                User u = new User();
                u.setUsername(p(req, "username"));
                String pwd = req.getParameter("pwd") == null ? "" : req.getParameter("pwd");
                u.setPhone(SmsService.normalizePhone(p(req, "phone")));
                u.setConvName(p(req, "conv_name"));
                u.setApplication("admin".equals(p(req, "application")) ? "admin" : "operator");
                u.setHeaderName(p(req, "header_name"));
                u.setTemplateId(p(req, "template_id"));
                u.setStatus("Y");
                if (!u.getUsername().matches("[A-Za-z0-9_.-]{3,50}")) return "Username must be 3-50 characters: letters, digits, . _ -";
                if (pwd.length() < 8) return "Password must be at least 8 characters.";
                if (!u.getPhone().isEmpty() && !SmsService.isValidPhone(u.getPhone())) return "Phone must be a 10-digit number.";
                if (u.getConvName().length() > 120 || u.getHeaderName().length() > 32 || u.getTemplateId().length() > 64)
                    return "Center max 120, header max 32, template ID max 64 characters.";
                if (!userDao.create(u, pwd)) return "Username '" + u.getUsername() + "' already exists.";
                session.setAttribute("flash", "User '" + u.getUsername() + "' created.");
                return null;
            }
            case "reset": {
                String pwd = req.getParameter("pwd") == null ? "" : req.getParameter("pwd");
                if (pwd.length() < 8) return "Password must be at least 8 characters.";
                if (!userDao.resetPassword(p(req, "username"), pwd)) return "User not found.";
                session.setAttribute("flash", "Password reset for '" + p(req, "username") + "'.");
                return null;
            }
            case "delete": {
                String name = p(req, "username");
                if (name.equalsIgnoreCase(me.getUsername())) return "You cannot delete your own account.";
                if (!userDao.delete(name)) return "User not found.";
                session.setAttribute("flash", "User '" + name + "' deleted.");
                return null;
            }
            default:
                return "Unknown action.";
        }
    }
}
