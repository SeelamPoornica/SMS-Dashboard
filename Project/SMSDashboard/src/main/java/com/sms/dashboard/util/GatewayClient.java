package com.sms.dashboard.util;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * SMS gateway client. With gateway.simulation=true no network call is made:
 * every valid 10-digit number succeeds EXCEPT numbers ending in "999", which simulate a link failure
 * (handy for testing linkfail1 / linkfail2 and retries).
 * In real mode it POSTs a form to gateway.url - adapt buildForm() to your provider's parameter names.
 */
public class GatewayClient {

    public static final class Result {
        public final boolean ok;
        public final String error;

        private Result(boolean ok, String error) {
            this.ok = ok;
            this.error = error;
        }

        public static Result success() { return new Result(true, null); }

        public static Result failure(String error) { return new Result(false, error); }
    }

    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    public Result send(String phone, String message, String header, String templateId) {
        if (phone == null || !phone.matches("\\d{10}")) return Result.failure("Invalid mobile number: " + phone);
        if (message == null || message.isBlank()) return Result.failure("Empty message body");
        if (header == null || header.isBlank() || templateId == null || templateId.isBlank())
            return Result.failure("Missing DLT header or template id");

        if (DbConnectionManager.getBoolean("gateway.simulation", true)) {
            return phone.endsWith("999") ? Result.failure("Simulated gateway link failure") : Result.success();
        }
        try {
            HttpRequest req = HttpRequest.newBuilder(URI.create(DbConnectionManager.get("gateway.url", "")))
                    .timeout(Duration.ofSeconds(20))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(buildForm(phone, message, header, templateId)))
                    .build();
            HttpResponse<String> resp = HTTP.send(req, HttpResponse.BodyHandlers.ofString());
            if (resp.statusCode() >= 200 && resp.statusCode() < 300) return Result.success();
            String body = resp.body() == null ? "" : resp.body();
            return Result.failure("Gateway HTTP " + resp.statusCode() + ": " + body.substring(0, Math.min(200, body.length())));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return Result.failure("Gateway call interrupted");
        } catch (IOException | IllegalArgumentException e) {
            return Result.failure("Gateway error: " + e.getMessage());
        }
    }

    private String buildForm(String phone, String message, String header, String templateId) {
        return "apikey=" + enc(DbConnectionManager.get("gateway.apiKey", ""))
                + "&sender=" + enc(header)
                + "&templateid=" + enc(templateId)
                + "&mobile=" + enc(phone)
                + "&message=" + enc(message);
    }

    private static String enc(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }
}
