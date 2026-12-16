package in.nic.sms.service;

import in.nic.sms.config.AppConfig;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import mode.SmsReport;

public class NicSmsClient {
    private final AppConfig config = AppConfig.get();

    public SendResult send(SmsReport m) {
        String mode = config.value("sms.mode", "mock");
        if ("mock".equalsIgnoreCase(mode)) return mock(m);
        if (!"http".equalsIgnoreCase(mode)) return SendResult.rejected("Unknown sms.mode: " + mode);
        return http(m);
    }

    /** Numbers ending 0000 always fail; numbers ending 1111 fail only on the first attempt. */
    private SendResult mock(SmsReport m) {
        if (m.getPhone().endsWith("0000") || (m.getPhone().endsWith("1111") && m.getRetryCount() == 0)) {
            return SendResult.linkFailure("Simulated link failure");
        }
        return SendResult.ok();
    }

    private SendResult http(SmsReport m) {
        String url = config.value("sms.gateway.url", "");
        String marker = config.value("sms.gateway.success.marker", "");
        if (url.isEmpty() || marker.isEmpty()) {
            return SendResult.rejected("Set sms.gateway.url and sms.gateway.success.marker");
        }
        try {
            StringBuilder body = new StringBuilder();
            add(body, "username", config.value("sms.gateway.username", ""));
            add(body, "pin", config.value("sms.gateway.pin", ""));
            add(body, "phone", "91" + m.getPhone());
            add(body, "message", m.getMessage());
            add(body, "header", m.getHeaderName());
            add(body, "entity", config.value("sms.gateway.entity.id", ""));
            add(body, "template", m.getTemplateId());

            HttpURLConnection con = (HttpURLConnection) new URL(url).openConnection();
            con.setRequestMethod("POST");
            con.setConnectTimeout(10000);
            con.setReadTimeout(20000);
            con.setDoOutput(true);
            con.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
            try (OutputStream out = con.getOutputStream()) {
                out.write(body.toString().getBytes(StandardCharsets.UTF_8));
            }
            int code = con.getResponseCode();
            if (code >= 500) return SendResult.linkFailure("Gateway HTTP " + code);
            if (code >= 400) return SendResult.rejected("Gateway HTTP " + code);
            try (InputStream in = con.getInputStream()) {
                String reply = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                return reply.contains(marker) ? SendResult.ok()
                        : SendResult.rejected("Gateway replied: " + reply.substring(0, Math.min(200, reply.length())));
            }
        } catch (IOException e) {
            return SendResult.linkFailure(e.getClass().getSimpleName() + ": " + e.getMessage());
        }
    }

    private void add(StringBuilder body, String key, String value) {
        if (body.length() > 0) body.append('&');
        String name = config.value("sms.gateway.param." + key, key);
        body.append(URLEncoder.encode(name, StandardCharsets.UTF_8)).append('=')
                .append(URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8));
    }
}
