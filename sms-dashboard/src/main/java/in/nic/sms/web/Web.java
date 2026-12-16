package in.nic.sms.web;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import mode.User;

/** Small request helpers shared by the servlets. */
final class Web {
    private Web() {
    }

    static String param(HttpServletRequest req, String name, int max) {
        String v = req.getParameter(name);
        if (v == null) return "";
        v = v.trim();
        return v.length() > max ? v.substring(0, max) : v;
    }

    static long number(HttpServletRequest req, String name, long def) {
        try {
            return Long.parseLong(param(req, name, 18));
        } catch (NumberFormatException e) {
            return def;
        }
    }

    static User user(HttpServletRequest req) {
        return (User) req.getAttribute("user");
    }

    static void view(HttpServletRequest req, HttpServletResponse res, String page)
            throws ServletException, IOException {
        req.getRequestDispatcher("/WEB-INF/jsp/" + page + ".jsp").forward(req, res);
    }

    /** Post-Redirect-Get with a one-time message. */
    static void redirect(HttpServletRequest req, HttpServletResponse res, String path, String message)
            throws IOException {
        req.getSession().setAttribute("flash", message);
        res.sendRedirect(req.getContextPath() + path);
    }
}
