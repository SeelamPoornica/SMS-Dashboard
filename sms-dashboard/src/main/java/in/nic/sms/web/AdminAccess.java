package in.nic.sms.web;

import mode.User;

public final class AdminAccess {
    private AdminAccess() {
    }

    public static boolean allows(String path, User user) {
        return !path.startsWith("/admin/") || (user != null && user.isAdmin());
    }
}
