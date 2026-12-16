package mode;

import java.io.Serializable;

public class User implements Serializable {
    private static final long serialVersionUID = 1L;
    private String username;
    private String application;
    private String status;
    private String headerName;
    private String templateId;
    private String phone;

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getApplication() {
        return application;
    }

    public void setApplication(String application) {
        this.application = application;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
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
    
    public String getPhone() { 
    	return phone; 
    } 
    public void setPhone(String phone) { 
    	this.phone = phone; 
    }

    public void setTemplateId(String templateId) {
        this.templateId = templateId;
    }

    public boolean isAdmin() {
        return "admin".equalsIgnoreCase(application);
    }

    public boolean isActive() {
        return "Y".equalsIgnoreCase(status);
    }
}
