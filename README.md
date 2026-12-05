# EventPrints — Event Posters & Certificates

Keeps every event's posters, certificates, banners and invitations in one place, with full version
history. **The latest uploaded version of each item is automatically "Ready to Print".**
Opened from Office Central with SSO (same pattern as SIS / Annual Day Gate Pass).

Stack: Java 17, Servlets, JSP + JSTL, JDBC (DAO), MySQL 8, Maven, Tomcat 10.1.

## How it works

| Screen | What you see |
|---|---|
| Events | List of events with poster / certificate counts, search, Active / Archived filter |
| Event page → **Ready to Print** | One tile per item showing only its latest version, with **Download for Print** and Preview |
| Event page → Upload | Type (Poster, Certificate, Banner, Invitation, Other) + Title + File + Remarks |
| Event page → Version history | Every version (v1, v2, v3…), who uploaded it and when, remarks, download |

- Uploading with the **same type and title** (e.g. Poster / "Main Poster") saves it as the next version.
- Each item also has an "Upload new version" box.
- A wrong upload can be **removed** by a Global user (with a reason) → the previous version becomes Ready to Print again. Removal is a soft delete; the file and audit trail stay.
- Archived events are read-only.

## Roles (sent by Office Central in the SSO token)

| Role | Can do |
|---|---|
| GLOBAL | Create / edit / archive events, upload, remove versions, see removed versions |
| EDITOR | Upload posters, certificates and new versions |
| VIEWER | View and download only |

## Security

- SSO: HMAC-SHA256 signed token, valid max 5 minutes, **one-time use** (nonce stored in DB), session regenerated on login.
- CSRF token on every POST; all output escaped with `c:out` / `fn:escapeXml` (XSS); only PreparedStatements (SQL injection).
- Uploads: allow-list of extensions (PDF, PNG, JPG, PSD, AI, CDR, TIFF), file signature checked against the extension, content type set by the server, random stored file names, size limit, no SVG/HTML.
- Files are served only to signed-in users; previews are sandboxed; downloads are `attachment`.
- Security headers (CSP, X-Frame-Options, nosniff, Referrer-Policy no-referrer), HttpOnly + Secure session cookie, 30-min timeout.
- Audit log (`ep_audit_log`): login, event create/update/archive, upload, download, version removal.

## Railway deployment (service "EventPrints" in the INVENTORY project)

Variables:

| Variable | Value |
|---|---|
| `MYSQLHOST` / `MYSQLPORT` / `MYSQLUSER` / `MYSQLPASSWORD` | references to the AnnualDay service's values (same MySQL server) |
| `EVENTPRINTS_DB_NAME` | `eventprints` (created automatically) |
| `EVENTPRINTS_SSO_SECRET` | 64 hex characters — **same value** on PInventory |
| `UPLOAD_DIR` | `/data/eventprints` (Railway volume mounted at `/data`) |
| `OFFICE_CENTRAL_URL` | `https://srsadmincentral.in/` |

Tables are created automatically on first start. Health check: `/health`.

## Office Central (PInventory) side

- `/eventprints/sso` (EventPrintsSsoServlet) checks the signed-in user and auto-posts a 60-second, single-use
  signed ticket to `EVENTPRINTS_BASE_URL/sso/login` — same method as Annual Day Gate Pass.
- UAMS rows are added at startup (project "EventPrints"):
  `eventprints.admin` (Global always) → GLOBAL, `eventprints.upload` → EDITOR, `eventprints.view` → VIEWER.
- Menu: School Management → "EventPrints (Posters & Certificates)".
- PInventory variables: `EVENTPRINTS_BASE_URL`, `EVENTPRINTS_SSO_SECRET`.
