package mode;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class SmsReport implements Serializable {
    private static final long serialVersionUID = 1L;
    private long id;
    private LocalDateTime dateTime;
    private String msgType;
    private String title;
    private String dateMeet;
    private String timeMeet;
    private String venueMeet;
    private String phone;
    private String empCode;
    private String status;
    private int retryCount;
    private String lastError;
    private String convenor;
    private String titleLabel;
    private String convName;
    private String message;
    private String headerName;
    private String templateId;
    private boolean replied;
    private String replyText;
    private LocalDateTime repliedAt;

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public LocalDateTime getDateTime() {
        return dateTime;
    }

    public void setDateTime(LocalDateTime dateTime) {
        this.dateTime = dateTime;
    }

    public String getMsgType() {
        return msgType;
    }

    public void setMsgType(String msgType) {
        this.msgType = msgType;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDateMeet() {
        return dateMeet;
    }

    public void setDateMeet(String dateMeet) {
        this.dateMeet = dateMeet;
    }

    public String getTimeMeet() {
        return timeMeet;
    }

    public void setTimeMeet(String timeMeet) {
        this.timeMeet = timeMeet;
    }

    public String getVenueMeet() {
        return venueMeet;
    }

    public void setVenueMeet(String venueMeet) {
        this.venueMeet = venueMeet;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmpCode() {
        return empCode;
    }

    public void setEmpCode(String empCode) {
        this.empCode = empCode;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public int getRetryCount() {
        return retryCount;
    }

    public void setRetryCount(int retryCount) {
        this.retryCount = retryCount;
    }

    public String getLastError() {
        return lastError;
    }

    public void setLastError(String lastError) {
        this.lastError = lastError;
    }

    public String getConvenor() {
        return convenor;
    }

    public void setConvenor(String convenor) {
        this.convenor = convenor;
    }

    public String getTitleLabel() {
        return titleLabel;
    }

    public void setTitleLabel(String titleLabel) {
        this.titleLabel = titleLabel;
    }

    public String getConvName() {
        return convName;
    }

    public void setConvName(String convName) {
        this.convName = convName;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getHeaderName() {
        return headerName;
    }

    public void setHeaderName(String headerName) {
        this.headerName = headerName;
    }

    public String getTemplateId() {
        return templateId;
    }

    public void setTemplateId(String templateId) {
        this.templateId = templateId;
    }

    public boolean isReplied() {
        return replied;
    }

    public void setReplied(boolean replied) {
        this.replied = replied;
    }

    public String getReplyText() {
        return replyText;
    }

    public void setReplyText(String replyText) {
        this.replyText = replyText;
    }

    public LocalDateTime getRepliedAt() {
        return repliedAt;
    }

    public void setRepliedAt(LocalDateTime repliedAt) {
        this.repliedAt = repliedAt;
    }

    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");

    public String getDateTimeText() {
        return dateTime == null ? "" : dateTime.format(FMT);
    }

    public String getRepliedAtText() {
        return repliedAt == null ? "" : repliedAt.format(FMT);
    }

    public boolean isRetryable() {
        return "linkfail1".equals(status) || "linkfail2".equals(status)
                || "failed".equals(status) || "not sent".equals(status);
    }

    public boolean isRepliable() {
        return "sent".equals(status) || "replied".equals(status);
    }
}
