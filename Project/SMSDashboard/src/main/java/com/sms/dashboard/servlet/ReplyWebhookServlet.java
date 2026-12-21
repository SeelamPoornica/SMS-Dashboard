package com.sms.dashboard.servlet;

import java.io.IOException;
import java.sql.SQLException;

import com.sms.dashboard.service.SmsService;
import com.sms.dashboard.util.DbConnectionManager;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Inbound reply webhook (not behind the login filter - protect it with webhook.secret / X-Webhook-Token).
 * POST /api/webhook/reply  with form fields  phone=...&replyText=...
 */
@WebServlet("/api/webhook/reply")
public class ReplyWebhookServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final transient SmsService service = new SmsService();

    private static String first(HttpServletRequest req, String... names) {
        for (String n : names) {
            String v = req.getParameter(n);
            if (v != null && !v.isBlank()) return v.trim();
        }
        return "";
    }

    private static void json(HttpServletResponse resp, int status, String body) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        resp.getWriter().write(body);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String secret = DbConnectionManager.get("webhook.secret", "");
        if (!secret.isEmpty() && !secret.equals(req.getHeader("X-Webhook-Token"))) {
            json(resp, 401, "{\"status\":\"unauthorized\"}");
            return;
        }
        String phone = SmsService.normalizePhone(first(req, "phone", "from", "sender"));
        String text = first(req, "replyText", "reply", "message", "text");
        if (!SmsService.isValidPhone(phone) || text.isEmpty()) {
            json(resp, 400, "{\"status\":\"error\",\"message\":\"phone (10 digits) and replyText are required\"}");
            return;
        }
        try {
            Long id = service.attachReplyByPhone(phone, text);
            if (id == null) json(resp, 404, "{\"status\":\"not_found\"}");
            else json(resp, 200, "{\"status\":\"ok\",\"reportId\":" + id + "}");
        } catch (SQLException e) {
            log("Webhook DB error", e);
            json(resp, 500, "{\"status\":\"error\",\"message\":\"database error\"}");
        }
    }
}
