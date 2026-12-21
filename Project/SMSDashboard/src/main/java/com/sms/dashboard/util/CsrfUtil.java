package com.sms.dashboard.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;

import jakarta.servlet.http.HttpSession;

/** CSRF token helpers: one random token per session, sent back in a hidden field named _csrf. */
public final class CsrfUtil {
    public static final String SESSION_KEY = "csrfToken";
    public static final String PARAM = "_csrf";
    public static final String HEADER = "X-CSRF-Token";
    private static final SecureRandom RANDOM = new SecureRandom();

    private CsrfUtil() {}

    public static String newToken() {
        byte[] b = new byte[32];
        RANDOM.nextBytes(b);
        StringBuilder sb = new StringBuilder(64);
        for (byte x : b) sb.append(String.format("%02x", x));
        return sb.toString();
    }

    /** Returns the session's token, creating one if missing. */
    public static String ensure(HttpSession session) {
        Object t = session.getAttribute(SESSION_KEY);
        if (t instanceof String) return (String) t;
        String n = newToken();
        session.setAttribute(SESSION_KEY, n);
        return n;
    }

    public static boolean matches(String expected, String given) {
        if (expected == null || given == null) return false;
        return MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), given.getBytes(StandardCharsets.UTF_8));
    }
}
