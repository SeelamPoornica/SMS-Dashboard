package com.sms.dashboard.model;

import java.io.Serializable;
import java.sql.Timestamp;
import java.util.List;

public class SmsReport implements Serializable {
    private static final long serialVersionUID = 1L;

    /** Statuses from which a retransmission is allowed. */
    public static final List<String> FAILED_STATUSES = List.of("linkfail1", "linkfail2", "not sent", "failed");

    private long id;
    private Timestamp dateTime;
    private String msgType, title, messageBody, headerName, templateId, dateMeet, timeMeet, venueMeet, phone, empCode, status;
    private int retryCount;
    private String lastError, convenor, titleLabel, convName;
    private boolean replied;
    private String replyText;
    private Timestamp repliedAt, updatedAt;

    public boolean isBulk() { return "bulk".equalsIgnoreCase(msgType); }
    public boolean isFailed() { return status != null && FAILED_STATUSES.contains(status); }

    public long getId() { return id; }
    public void setId(long v) { this.id = v; }
    public Timestamp getDateTime() { return dateTime; }
    public void setDateTime(Timestamp v) { this.dateTime = v; }
    public String getMsgType() { return msgType; }
    public void setMsgType(String v) { this.msgType = v; }
    public String getTitle() { return title; }
    public void setTitle(String v) { this.title = v; }
    public String getMessageBody() { return messageBody; }
    public void setMessageBody(String v) { this.messageBody = v; }
    public String getHeaderName() { return headerName; }
    public void setHeaderName(String v) { this.headerName = v; }
    public String getTemplateId() { return templateId; }
    public void setTemplateId(String v) { this.templateId = v; }
    public String getDateMeet() { return dateMeet; }
    public void setDateMeet(String v) { this.dateMeet = v; }
    public String getTimeMeet() { return timeMeet; }
    public void setTimeMeet(String v) { this.timeMeet = v; }
    public String getVenueMeet() { return venueMeet; }
    public void setVenueMeet(String v) { this.venueMeet = v; }
    public String getPhone() { return phone; }
    public void setPhone(String v) { this.phone = v; }
    public String getEmpCode() { return empCode; }
    public void setEmpCode(String v) { this.empCode = v; }
    public String getStatus() { return status; }
    public void setStatus(String v) { this.status = v; }
    public int getRetryCount() { return retryCount; }
    public void setRetryCount(int v) { this.retryCount = v; }
    public String getLastError() { return lastError; }
    public void setLastError(String v) { this.lastError = v; }
    public String getConvenor() { return convenor; }
    public void setConvenor(String v) { this.convenor = v; }
    public String getTitleLabel() { return titleLabel; }
    public void setTitleLabel(String v) { this.titleLabel = v; }
    public String getConvName() { return convName; }
    public void setConvName(String v) { this.convName = v; }
    public boolean isReplied() { return replied; }
    public void setReplied(boolean v) { this.replied = v; }
    public String getReplyText() { return replyText; }
    public void setReplyText(String v) { this.replyText = v; }
    public Timestamp getRepliedAt() { return repliedAt; }
    public void setRepliedAt(Timestamp v) { this.repliedAt = v; }
    public Timestamp getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Timestamp v) { this.updatedAt = v; }
}
