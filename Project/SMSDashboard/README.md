# SMS Dashboard & Dispatch Management System

Eclipse Dynamic Web Project - Jakarta Servlet 6.0, JSP/JSTL, plain JDBC, MySQL, Tomcat 10.1, JDK 17/21.

## 1. Prerequisites
* JDK 17 or 21 (Temurin/OpenJDK), Eclipse IDE for Enterprise Java and Web Developers (2023-09+), Apache Tomcat 10.1.x, MySQL 8.x
* Jars to download from Maven Central and place in `WebContent/WEB-INF/lib/`:
  * `mysql-connector-j-8.x.jar` (com.mysql:mysql-connector-j)
  * `jakarta.servlet.jsp.jstl-api-3.0.0.jar` (jakarta.servlet.jsp.jstl:jakarta.servlet.jsp.jstl-api)
  * `jakarta.servlet.jsp.jstl-3.0.1.jar` (org.glassfish.web:jakarta.servlet.jsp.jstl)

## 2. Database
```
mysql -u root -p < database/setup_sms_dashboard.sql
```
MySQL shell alternative: `mysql> source C:/path/to/database/setup_sms_dashboard.sql;`
Workbench: Server > Data Import > "Import from Self-Contained File" > pick the .sql > Start Import
(or File > Open SQL Script, then run it with the lightning-bolt button).

Export schema + data:
```
mysqldump -u root -p --databases sms_dashboard --routines --single-transaction > sms_dashboard_full.sql
mysqldump -u root -p --no-data  --databases sms_dashboard > sms_dashboard_schema.sql
mysqldump -u root -p --no-create-info sms_dashboard       > sms_dashboard_data.sql
```
Workbench: Server > Data Export > tick `sms_dashboard` > "Dump Structure and Data" > "Export to Self-Contained File" > Start Export.

## 3. Eclipse
1. Window > Preferences > Java > Installed JREs > Add > Standard VM > JDK 17/21 home. Compiler compliance: Java > Compiler = 17 or 21.
2. Window > Preferences > Server > Runtime Environments > Add > Apache Tomcat v10.1 > point at the Tomcat folder, choose the JDK.
3. File > New > Dynamic Web Project. Name `SMSDashboard`. Target runtime: Tomcat 10.1. Dynamic web module version: **6.0**. Configuration: Default.
4. Next > Next. Source folder `src/main/java`; Content directory **WebContent**; tick "Generate web.xml deployment descriptor". Finish.
5. Copy from this zip into the project (overwrite web.xml): `src/main/java/**` (includes `db.properties` and packages `com.sms.dashboard.{model,dao,service,servlet,util}`) and everything inside `WebContent/`. Refresh (F5). Keep `database/` too.
6. Put the three jars in `WebContent/WEB-INF/lib` (Eclipse adds them to Web App Libraries automatically). Project > Clean.
7. Edit `src/main/java/db.properties` (`db.url`, `db.username`, `db.password`). Environment variables `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `GATEWAY_SIMULATION` override the file.
8. Right-click project > Run As > Run on Server > Tomcat v10.1 > Finish.

## 4. URLs (context path `/SMSDashboard`, port 8080)
* http://localhost:8080/SMSDashboard/login
* /dashboard, /compose, /templates (admin), /users (admin), POST /api/webhook/reply

| Role | Username | Password |
|---|---|---|
| Administrator | `admin` | `admin123` |
| Operator | `operator` | `operator123` |
| Operator (Hyderabad) | `hyd_ops` | `hyd12345` |
| Disabled (login must fail) | `olduser` | `old12345` |

## 5. Test script
1. Open `/dashboard` while logged out -> redirected to `/login`. Log in as `operator` / wrong password -> error; `olduser` -> rejected.
2. Security: a POST without the hidden `_csrf` field returns 403; after login the session id changes; disabling a user in MySQL (`UPDATE ws_login SET status='N' ...`) locks them out on their next click.
2b. Time filter: from `2026-12-15T08:00` to `2026-12-15T12:00` -> ids 1-8 (not 11 or 12). Use Next/Prev and Export CSV: the same window is kept. Try From-only and To-only.
3. Click status chips (sent, linkfail1, ...), center, reply and keyword filters.
4. `/users` (admin): click **Send SMS** on a user -> compose pre-filled with phone, center, header, template ID, body. Dashboard **Reuse** does the same.
5. Compose single: 10-digit number, "Send immediately" -> status `sent`. Number ending `999` -> `linkfail1` (simulation); **Retry** -> `linkfail2`, retry_count increments.
6. Compose bulk: `9000000001, 9000000002 9000000999` -> `linkfail1` with 1 pending; Retry only touches the pending number (sms_bulk column shows counts).
7. Bulk message #4 has 2 `pending` + 2 `sent` recipients: Retry -> only the 2 pending are sent. **Retry All Failed** retries every failed/unsent row; `sent` rows are never touched.
8. **Log Reply** on any row -> status `replied`, reply text and time shown.
9. Webhook:
   `curl -X POST http://localhost:8080/SMSDashboard/api/webhook/reply -d "phone=9876511004" -d "replyText=Thanks, noted"`
   (if `webhook.secret` is set add `-H "X-Webhook-Token: <secret>"`).
10. "Queue" dispatch -> status `inqueue`; the background worker sends it within ~`queue.worker.seconds` (default 60s).
11. `/templates` and `/users` as admin: create / activate / deactivate / delete, reset password. As `operator` these redirect to the dashboard.

## Security features (v2)
* **Password hashing**: salted PBKDF2-HMAC-SHA256, 120,000 iterations, stored as `pbkdf2_sha256$120000$<salt>$<hash>` in `ws_login.pwd` (`util/PasswordUtil`). Sample users in the SQL script are already hashed (same passwords as the table above). To hash a password by hand: `java -cp WEB-INF/classes com.sms.dashboard.util.PasswordUtil MyPassword1`. Minimum password length is 8.
* **CSRF protection**: a random token per session is placed in a hidden `_csrf` field of every POST form and checked by `AuthFilter` (also accepted in header `X-CSRF-Token`). A POST without it gets HTTP 403. Logout is a POST for this reason.
* **Security headers** on every response: Content-Security-Policy, X-Frame-Options, X-Content-Type-Options, Referrer-Policy, Permissions-Policy (and HSTS over HTTPS).
* **IP allow-list**: `security.allowed.ips` in `db.properties` (or env `SECURITY_ALLOWED_IPS`), comma-separated, exact or `prefix*`; empty means everyone. Example: `192.168.1.*,127.0.0.1`.
* **Signed-in user reloaded on every request**: a disabled or deleted account loses access immediately.
* **Connection pool**: `db.pool.size` (default 10, 0 = off), built on `DriverManager`; `close()` returns the connection to the pool.
* **Dashboard page size** 10 / 25 / 50 (the *Rows* drop-down).
* The reply webhook is not behind the login or CSRF check; protect it with `webhook.secret`.
* If you had imported the old script (plain-text passwords), drop the database and re-import, or reset each password from the Users page.

## Notes
* Real gateway: set `gateway.simulation=false`, `gateway.url`, `gateway.apiKey`; adapt `GatewayClient.buildForm()` to your provider's field names.
* If MySQL Connector/J complains about the time zone, change `serverTimezone` in `db.url`.
