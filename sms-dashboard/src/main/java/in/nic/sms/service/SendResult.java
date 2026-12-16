package in.nic.sms.service;

public class SendResult {
    private final boolean success;
    private final boolean linkFailure;
    private final String error;

    private SendResult(boolean success, boolean linkFailure, String error) {
        this.success = success;
        this.linkFailure = linkFailure;
        this.error = error;
    }

    public static SendResult ok() {
        return new SendResult(true, false, null);
    }

    public static SendResult linkFailure(String error) {
        return new SendResult(false, true, error);
    }

    public static SendResult rejected(String error) {
        return new SendResult(false, false, error);
    }

    public boolean isSuccess() {
        return success;
    }

    public boolean isLinkFailure() {
        return linkFailure;
    }

    public String getError() {
        return error;
    }
}
