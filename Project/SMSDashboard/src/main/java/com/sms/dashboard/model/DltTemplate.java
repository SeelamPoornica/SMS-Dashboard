package com.sms.dashboard.model;

import java.io.Serializable;

public class DltTemplate implements Serializable {
    private static final long serialVersionUID = 1L;
    private long id;
    private String name, headerName, templateId, body;
    private boolean active;

    public long getId() { return id; }
    public void setId(long v) { this.id = v; }
    public String getName() { return name; }
    public void setName(String v) { this.name = v; }
    public String getHeaderName() { return headerName; }
    public void setHeaderName(String v) { this.headerName = v; }
    public String getTemplateId() { return templateId; }
    public void setTemplateId(String v) { this.templateId = v; }
    public String getBody() { return body; }
    public void setBody(String v) { this.body = v; }
    public boolean isActive() { return active; }
    public void setActive(boolean v) { this.active = v; }
}
