package com.sms.dashboard.model;

import java.io.Serializable;

public class User implements Serializable {
    private static final long serialVersionUID = 1L;
    private String username, pwd, phone, convName, application, status, headerName, templateId;

    public boolean isAdmin() { return "admin".equalsIgnoreCase(application); }

    public String getUsername() { return username; }
    public void setUsername(String v) { this.username = v; }
    public String getPwd() { return pwd; }
    public void setPwd(String v) { this.pwd = v; }
    public String getPhone() { return phone; }
    public void setPhone(String v) { this.phone = v; }
    public String getConvName() { return convName; }
    public void setConvName(String v) { this.convName = v; }
    public String getApplication() { return application; }
    public void setApplication(String v) { this.application = v; }
    public String getStatus() { return status; }
    public void setStatus(String v) { this.status = v; }
    public String getHeaderName() { return headerName; }
    public void setHeaderName(String v) { this.headerName = v; }
    public String getTemplateId() { return templateId; }
    public void setTemplateId(String v) { this.templateId = v; }
}
