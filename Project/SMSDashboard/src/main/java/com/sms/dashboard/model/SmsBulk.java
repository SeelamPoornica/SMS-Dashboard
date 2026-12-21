package com.sms.dashboard.model;

import java.io.Serializable;
import java.sql.Timestamp;

public class SmsBulk implements Serializable {
    private static final long serialVersionUID = 1L;
    private long slNo, reportId;
    private String phone, result, lastError;
    private Timestamp sentAt;

    public long getSlNo() { return slNo; }
    public void setSlNo(long v) { this.slNo = v; }
    public long getReportId() { return reportId; }
    public void setReportId(long v) { this.reportId = v; }
    public String getPhone() { return phone; }
    public void setPhone(String v) { this.phone = v; }
    public String getResult() { return result; }
    public void setResult(String v) { this.result = v; }
    public String getLastError() { return lastError; }
    public void setLastError(String v) { this.lastError = v; }
    public Timestamp getSentAt() { return sentAt; }
    public void setSentAt(Timestamp v) { this.sentAt = v; }
}
