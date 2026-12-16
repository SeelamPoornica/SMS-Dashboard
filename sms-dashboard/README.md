# SMS Dashboard: setup, run and test

Needs JDK 11+, Tomcat 10.1, MySQL 8+, Eclipse IDE for Enterprise Java.

## 1. MySQL (localhost)

    mysql -u root -p < schema.sql

Then in the MySQL shell, using your own password:

    CREATE USER 'sms_app'@'localhost' IDENTIFIED BY 'change_me';
    GRANT SELECT, INSERT, UPDATE, DELETE ON sms_dashboard.* TO 'sms_app'@'localhost';

Put the same password in `src/main/resources/db.properties`.

## 2. Eclipse and Tomcat

1. Copy `src/` into your Dynamic Web Project (or import this folder into one).
2. Project Properties > Java Build Path > Source: add `src/main/java` and `src/main/resources`.
3. Deployment Assembly: `src/main/java` and `src/main/resources` -> `WEB-INF/classes`; `src/main/webapp` -> `/`.
4. Add these to `src/main/webapp/WEB-INF/lib` (not included, download from Maven Central):
   - `com.mysql:mysql-connector-j` 9.x
   - `jakarta.servlet.jsp.jstl:jakarta.servlet.jsp.jstl-api` 3.0.0
   - `org.glassfish.web:jakarta.servlet.jsp.jstl` 3.0.1
5. Add Tomcat 10.1 as the Targeted Runtime (this supplies the Servlet API and connection pool).
6. Run on Server, then open `http://localhost:8080/sms-dashboard/`.
7. Sign in as `admin` / `Admin@123` and reset the password under Users.

## 3. Remote MySQL

Either edit `db.properties`, or set environment variables (Tomcat launch configuration > Environment):

    DB_URL=jdbc:mysql://db.example.internal:3306/sms_dashboard?characterEncoding=UTF-8&preserveInstants=false&sslMode=REQUIRED
    DB_USER=sms_app
    DB_PASSWORD=your_password

On the server: create the user for the app server's address (`'sms_app'@'10.0.0.5'`), allow that address
through the firewall on port 3306, and set `bind-address` so MySQL listens on that network.
Keep the JVM and MySQL in the same time zone, because retry timing compares database times.

To open the dashboard from other machines, set `security.allowed.ips`
(for example `127.0.0.1,::1,10.0.0.0/24`) and serve it over HTTPS.

## 4. Going live with the NIC gateway

The default `sms.mode=mock` sends nothing. For real sending set `sms.mode=http`, the gateway URL,
credentials, entity ID, parameter names and success marker in `application.properties`.
The parameter names shipped are placeholders: check them, the `91` phone prefix and the request method
against your NIC API document, and test with your own number first. Replace the sample header and template IDs.

## 5. Status meanings

| Status | Meaning |
|---|---|
| not sent | saved but never queued; the worker ignores it until you click Retry |
| inqueue | waiting for, or being handled by, the sender |
| sent | accepted by the gateway (not a handset delivery receipt) |
| linkfail1 | link failure on the first attempt; retried automatically once after 120 s |
| linkfail2 | link failure after a retry; retry manually |
| failed | gateway rejected the request |
| replied | a reply was recorded by hand |

## 6. Test checklist

In mock mode, numbers ending `1111` fail once and then succeed; numbers ending `0000` always fail.
Seed rows 3 and 6 are picked up by the worker, so they change within about 2 minutes of startup.

**(a) Date and time range** (seed rows are dated relative to when you ran `schema.sql`)
- [ ] From = 3.5 days before seeding, To = 1.5 days before: only rows 3 and 4.
- [ ] From only = 36 hours before seeding: rows 5, 6 and anything newer.
- [ ] To only = 3.5 days before seeding: rows 1 and 2.
- [ ] Page links, status cards and Export CSV keep the same range.

**(b) Failure and retransmission**
- [ ] Compose to `9876541111`, Send immediately: `linkfail1`, retries 0, error shown.
- [ ] Click Retry within 2 minutes: `inqueue`, retries 1; refresh after about 10 s: `sent`, error cleared.
- [ ] Compose to `9876540000`, then Retry: `linkfail2`, retries 1.
- [ ] Retry all failed re-queues only linkfail1, linkfail2 and failed rows matching the filters.

**(c) Reply tracking**
- [ ] On a sent row, Record reply and save: status `replied`, text and time shown, replied card goes up.
- [ ] Tick Replied only: the row is listed.

**Also check**
- [ ] A `user` role account gets 403 on `/admin/users`.
- [ ] Two numbers on separate lines create two rows, plus two rows in `sms_bulk`.

## 7. Differences from the brief

- `AppConfig` is in `in.nic.sms.config`: classes in packages cannot import from the default package.
- Added `message`, `header_name`, `template_id`, `claimed_at` to `sms_report` (needed for search,
  background sending and preventing double sends).
- A bulk send makes one `sms_report` row and one `sms_bulk` row per recipient, so each can be retried and replied to.
- Added `in/nic/sms/web/Web.java` (shared helpers).
- Logging uses `java.util.logging`; `logback.xml` is inactive unless you add SLF4J and Logback.
- All signed-in users see all messages. There is no login attempt limit.

## Tomcat 9

Change `jakarta.servlet` imports to `javax.servlet`, use JSTL 1.2 with its `http://java.sun.com/jsp/jstl/...`
URIs, and change the `web.xml` header to version 4.0.
