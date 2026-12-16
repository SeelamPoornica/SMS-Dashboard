package in.nic.sms.web;

import in.nic.sms.dao.TemplateDao;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

public class TemplateAdminServlet extends HttpServlet {
    private static final long serialVersionUID = 1L;
    private final TemplateDao templates = new TemplateDao();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws ServletException, IOException {
        req.setAttribute("templates", templates.list(false));
        Web.view(req, res, "templates");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        String action = Web.param(req, "action", 20);
        String message = "Template updated.";
        if ("create".equals(action)) {
            String name = Web.param(req, "name", 120);
            String header = Web.param(req, "headerName", 32);
            String templateId = Web.param(req, "templateId", 64);
            if (name.isEmpty() || header.isEmpty() || templateId.isEmpty()) {
                message = "Name, header and template ID are required.";
            } else {
                templates.create(name, header, templateId, Web.param(req, "body", 1000));
                message = "Template created.";
            }
        } else if ("toggle".equals(action)) {
            templates.toggle(Web.number(req, "id", 0));
        } else if ("delete".equals(action)) {
            templates.delete(Web.number(req, "id", 0));
            message = "Template deleted.";
        }
        Web.redirect(req, res, "/admin/templates", message);
    }
}
