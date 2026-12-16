package in.nic.sms.web;

import in.nic.sms.config.AppConfig;
import java.net.InetAddress;
import java.net.UnknownHostException;

public class IPAccessChecker {
    private final String[] rules = AppConfig.get().value("security.allowed.ips", "").split(",");

    public boolean isAllowed(String ip) {
        boolean any = false;
        for (String rule : rules) {
            String r = rule.trim();
            if (r.isEmpty()) continue;
            any = true;
            if (r.equals(ip) || (r.contains("/") && inCidr(ip, r))) return true;
        }
        return !any;
    }

    private static boolean inCidr(String ip, String cidr) {
        try {
            String[] p = cidr.split("/");
            int bits = Integer.parseInt(p[1]);
            byte[] a = InetAddress.getByName(ip).getAddress();
            byte[] b = InetAddress.getByName(p[0]).getAddress();
            if (a.length != 4 || b.length != 4 || bits < 0 || bits > 32) return false;
            int mask = bits == 0 ? 0 : -1 << (32 - bits);
            return (toInt(a) & mask) == (toInt(b) & mask);
        } catch (UnknownHostException | NumberFormatException e) {
            return false;
        }
    }

    private static int toInt(byte[] a) {
        return (a[0] & 255) << 24 | (a[1] & 255) << 16 | (a[2] & 255) << 8 | (a[3] & 255);
    }
}
