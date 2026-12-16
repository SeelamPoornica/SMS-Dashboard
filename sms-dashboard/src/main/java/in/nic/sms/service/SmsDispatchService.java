package in.nic.sms.service;

import in.nic.sms.config.AppConfig;
import in.nic.sms.dao.SmsBulkDao;
import in.nic.sms.dao.SmsReportDao;
import java.util.logging.Level;
import java.util.logging.Logger;
import mode.SmsReport;

public class SmsDispatchService {
    private static final Logger LOG = Logger.getLogger(SmsDispatchService.class.getName());
    private final SmsReportDao reports = new SmsReportDao();
    private final SmsBulkDao bulk = new SmsBulkDao();
    private final NicSmsClient client = new NicSmsClient();

    /** Sends one queued row. Returns false if another thread already owns it. */
    public boolean dispatch(long id) {
        if (!reports.claim(id)) return false;
        SmsReport m = reports.find(id);
        if (m == null) return false;
        SendResult result;
        try {
            result = client.send(m);
        } catch (RuntimeException e) {
            LOG.log(Level.SEVERE, "Send crashed for id " + id, e);
            result = SendResult.rejected("Internal error: " + e.getClass().getSimpleName());
        }
        String status = "sent";
        if (!result.isSuccess()) {
            status = !result.isLinkFailure() ? "failed" : m.getRetryCount() == 0 ? "linkfail1" : "linkfail2";
        }
        reports.complete(id, status, result.getError());
        bulk.recordResult(id, result.isSuccess(), result.getError());
        return true;
    }

    public void processQueue() {
        AppConfig c = AppConfig.get();
        for (long id : reports.dueIds(c.intValue("sms.worker.auto.retries", 1),
                c.intValue("sms.worker.retry.delay.seconds", 120), c.intValue("sms.worker.batch", 50))) {
            if (Thread.currentThread().isInterrupted()) return;
            dispatch(id);
        }
    }
}
