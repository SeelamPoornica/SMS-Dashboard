package in.nic.sms.web;

import in.nic.sms.dao.UserDao;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.UUID;
import mode.User;

/** IP allow list, security headers, CSRF token, login and admin checks. */
public class AuthFilter implements Filter {
    private final IPAccessChecker ips = new IPAccessChecker();
    private final UserDao users = new UserDao();

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;
        if (!ips.isAllowed(req.getRemoteAddr())) {
            res.sendError(403);
            return;
        }
        req.setCharacterEncoding("UTF-8");
        res.setHeader("X-Frame-Options", "DENY");
        res.setHeader("X-Content-Type-Options", "nosniff");
        res.setHeader("Content-Security-Policy", "default-src 'self'");

        String path = req.getServletPath();
        if (path.startsWith("/css/") || path.startsWith("/js/")) {
            chain.doFilter(req, res);
            return;
        }
        res.setHeader("Cache-Control", "no-store");

        HttpSession session = req.getSession();
        String token = (String) session.getAttribute("csrf");
        if (token == null) {
            token = UUID.randomUUID().toString();
            session.setAttribute("csrf", token);
        }
        if ("POST".equals(req.getMethod()) && !token.equals(req.getParameter("csrf"))) {
            if ("/login".equals(path)) {
                res.sendRedirect(req.getContextPath() + "/login");
            } else {
                res.sendError(403);
            }
            return;
        }
        if ("/login".equals(path)) {
            chain.doFilter(req, res);
            return;
        }
        String name = (String) session.getAttribute("username");
        // Reloaded on every request so deleted or demoted users lose access at once
        User user = name == null ? null : users.find(name);
        if (user == null || !user.isActive()) {
            res.sendRedirect(req.getContextPath() + "/login");
            return;
        }
        if (!AdminAccess.allows(path, user)) {
            res.sendError(403);
            return;
        }
        req.setAttribute("user", user);
        chain.doFilter(req, res);
    }
}
