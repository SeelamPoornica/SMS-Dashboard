package com.sms.dashboard.util;

import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import com.sms.dashboard.dao.UserDao;
import com.sms.dashboard.model.User;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.FilterConfig;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Runs before every request. In order it:
 *  1. adds security headers;
 *  2. checks the client address against the optional allow-list (security.allowed.ips);
 *  3. lets static files and the shared-secret webhook straight through;
 *  4. verifies the CSRF token on every POST;
 *  5. for protected pages: requires a login, RELOADS the user from the database (a disabled or deleted
 *     account loses access immediately), enforces the administrator rule, disables caching and moves
 *     one-time flash messages from the session to the request.
 */
@WebFilter("/*")
public class AuthFilter implements Filter {
    private static final Set<String> PROTECTED = Set.of("/dashboard", "/compose", "/templates", "/users");
    private static final Set<String> ADMIN_ONLY = Set.of("/templates", "/users");
    private static final String CSP = "default-src 'self'; img-src 'self' data:; style-src 'self'; script-src 'self'; "
            + "frame-ancestors 'none'; form-action 'self'; base-uri 'self'";

    private final transient UserDao userDao = new UserDao();
    private List<String> allowedIps = new ArrayList<>();

    @Override
    public void init(FilterConfig config) {
        allowedIps = new ArrayList<>();
        for (String s : DbConnectionManager.get("security.allowed.ips", "").split(",")) {
            if (!s.isBlank()) allowedIps.add(s.trim());
        }
    }

    /** Exact addresses, or a prefix ending in * (for example 192.168.1.*). Empty list means everybody. */
    private boolean clientAllowed(String addr) {
        if (allowedIps.isEmpty()) return true;
        boolean loopback = "127.0.0.1".equals(addr) || "0:0:0:0:0:0:0:1".equals(addr) || "::1".equals(addr);
        for (String rule : allowedIps) {
            if (rule.equals(addr)) return true;
            if (rule.endsWith("*") && addr.startsWith(rule.substring(0, rule.length() - 1))) return true;
            if (loopback && ("127.0.0.1".equals(rule) || "::1".equals(rule) || "localhost".equals(rule))) return true;
        }
        return false;
    }

    private void addSecurityHeaders(HttpServletRequest req, HttpServletResponse resp) {
        resp.setHeader("X-Content-Type-Options", "nosniff");
        resp.setHeader("X-Frame-Options", "DENY");
        resp.setHeader("Referrer-Policy", "same-origin");
        resp.setHeader("Content-Security-Policy", CSP);
        resp.setHeader("Permissions-Policy", "geolocation=(), camera=(), microphone=()");
        if (req.isSecure()) resp.setHeader("Strict-Transport-Security", "max-age=31536000");
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;
        String ctx = req.getContextPath();

        addSecurityHeaders(req, resp);
        if (!clientAllowed(req.getRemoteAddr())) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Access from this address is not permitted.");
            return;
        }

        String path = req.getServletPath();
        if (path.startsWith("/css/") || path.startsWith("/js/") || path.startsWith("/images/")
                || "/api/webhook/reply".equals(path)) { // webhook has its own shared secret, no browser session
            chain.doFilter(request, response);
            return;
        }

        if ("/login".equals(path) && "GET".equalsIgnoreCase(req.getMethod())) {
            CsrfUtil.ensure(req.getSession(true)); // token for the login form
        }

        if ("POST".equalsIgnoreCase(req.getMethod())) {
            HttpSession s = req.getSession(false);
            String expected = s == null ? null : (String) s.getAttribute(CsrfUtil.SESSION_KEY);
            String given = req.getParameter(CsrfUtil.PARAM);
            if (given == null) given = req.getHeader(CsrfUtil.HEADER);
            if (!CsrfUtil.matches(expected, given)) {
                resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Invalid or missing security token. Reload the page and try again.");
                return;
            }
        }

        if (!PROTECTED.contains(path)) {
            chain.doFilter(request, response);
            return;
        }

        HttpSession session = req.getSession(false);
        User sessionUser = session == null ? null : (User) session.getAttribute("user");
        if (sessionUser == null) {
            resp.sendRedirect(ctx + "/login");
            return;
        }
        User user;
        try {
            user = userDao.findActive(sessionUser.getUsername()); // reload on every request
        } catch (SQLException e) {
            throw new ServletException("Could not verify the signed-in user", e);
        }
        if (user == null) {
            session.invalidate();
            req.getSession(true).setAttribute("loginMessage", "Your account is disabled or no longer exists.");
            resp.sendRedirect(ctx + "/login");
            return;
        }
        session.setAttribute("user", user);
        CsrfUtil.ensure(session);

        if (ADMIN_ONLY.contains(path) && !user.isAdmin()) {
            session.setAttribute("flashError", "Administrator access is required for that page.");
            resp.sendRedirect(ctx + "/dashboard");
            return;
        }

        resp.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
        resp.setHeader("Pragma", "no-cache");
        resp.setDateHeader("Expires", 0);

        if (!"csv".equals(req.getParameter("export"))) {
            for (String key : new String[] {"flash", "flashError"}) {
                Object v = session.getAttribute(key);
                if (v != null) {
                    req.setAttribute(key, v);
                    session.removeAttribute(key);
                }
            }
        }
        chain.doFilter(request, response);
    }
}
