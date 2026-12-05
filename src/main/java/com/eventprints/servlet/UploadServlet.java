package com.eventprints.servlet;

import com.eventprints.bean.Artwork;
import com.eventprints.bean.ArtworkVersion;
import com.eventprints.bean.Event;
import com.eventprints.bean.SessionUser;
import com.eventprints.dao.ArtworkDAO;
import com.eventprints.dao.AuditDAO;
import com.eventprints.dao.EventDAO;
import com.eventprints.security.FileTypes;
import com.eventprints.util.AppConfig;
import com.eventprints.util.Web;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.*;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.SQLException;
import java.util.HexFormat;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Upload a poster/certificate. Either:
 *  - new artwork:      eventId + type + title + file   (if the same type+title exists, it becomes a new version)
 *  - new version:      eventId + artworkId + file
 * The newest upload automatically becomes "Ready to Print".
 */
@WebServlet("/upload")
@MultipartConfig(maxFileSize = 100L * 1024 * 1024, maxRequestSize = 101L * 1024 * 1024, fileSizeThreshold = 1024 * 1024)
public class UploadServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(UploadServlet.class.getName());
    private static final Set<String> TYPES = Set.of("POSTER", "CERTIFICATE", "BANNER", "INVITATION", "OTHER");

    private final EventDAO eventDAO = new EventDAO();
    private final ArtworkDAO artworkDAO = new ArtworkDAO();
    private final AuditDAO audit = new AuditDAO();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (!Web.csrfOk(req)) { Web.forbidden(resp, "Invalid request (CSRF)"); return; }
        SessionUser u = Web.user(req);
        if (!u.isCanUpload()) { Web.forbidden(resp, "You do not have upload permission"); return; }

        Integer eventId = Web.intParam(req, "eventId");
        Integer artworkId = Web.intParam(req, "artworkId");
        if (eventId == null) { resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "Event missing"); return; }
        String back = req.getContextPath() + "/event?id=" + eventId;

        String type = null, title = null;
        Path tmp = null, finalPath = null;
        try {
            Event ev = eventDAO.get(eventId);
            if (ev == null) { resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Event not found"); return; }
            if (!"ACTIVE".equals(ev.getStatus())) {
                Web.flash(req, "err", "This event is archived. Re-activate it to upload.");
                resp.sendRedirect(back);
                return;
            }

            if (artworkId != null) {
                Artwork a = artworkDAO.get(artworkId);
                if (a == null || a.getEventId() != eventId) {
                    resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Item not found");
                    return;
                }
                title = a.getTitle();
            } else {
                type = req.getParameter("type");
                title = Web.text(req, "title", 150);
                if (type == null || !TYPES.contains(type)) throw new IllegalArgumentException("Choose a valid type");
                if (title == null) throw new IllegalArgumentException("Title is required (e.g. Main Poster, Participation Certificate)");
            }
            String remarks = Web.text(req, "remarks", 500);

            Part part = req.getPart("file");
            if (part == null || part.getSize() == 0) throw new IllegalArgumentException("Please choose a file");
            if (part.getSize() > AppConfig.maxUploadBytes()) {
                throw new IllegalArgumentException("File is larger than " + (AppConfig.maxUploadBytes() / (1024 * 1024)) + " MB");
            }
            String original = FileTypes.cleanName(part.getSubmittedFileName());
            String ext = FileTypes.extension(original);
            FileTypes.Type ft = FileTypes.forExtension(ext);
            if (ft == null) throw new IllegalArgumentException("Allowed files: PDF, PNG, JPG, PSD, AI, CDR, TIFF");

            // Copy to a temp file inside the upload dir, hashing and checking signature
            Path dir = AppConfig.uploadDir();
            tmp = Files.createTempFile(dir, "up-", ".part");
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] head = new byte[8];
            int headLen;
            long size;
            try (InputStream in = new DigestInputStream(part.getInputStream(), md);
                 OutputStream out = Files.newOutputStream(tmp, StandardOpenOption.TRUNCATE_EXISTING)) {
                headLen = in.readNBytes(head, 0, head.length);
                out.write(head, 0, headLen);
                size = headLen + in.transferTo(out);
            }
            if (!FileTypes.matchesSignature(ft, head, headLen)) {
                throw new IllegalArgumentException("The file content does not match its ." + ext + " extension");
            }

            String stored = UUID.randomUUID().toString().replace("-", "") + "." + ext;
            finalPath = dir.resolve(stored).normalize();
            if (!finalPath.startsWith(dir)) throw new IllegalStateException("Bad path");
            Files.move(tmp, finalPath, StandardCopyOption.ATOMIC_MOVE);
            tmp = null;

            ArtworkVersion v = new ArtworkVersion();
            v.setOriginalName(original);
            v.setStoredName(stored);
            v.setContentType(ft.contentType());
            v.setSizeBytes(size);
            v.setSha256(HexFormat.of().formatHex(md.digest()));
            v.setRemarks(remarks);

            int versionNo = artworkDAO.addVersion(artworkId, eventId, type, title, v, u.getUsername());
            finalPath = null; // saved successfully, keep file

            audit.log(u.getUsername(), "UPLOAD", "VERSION", (long) v.getId(),
                    "event=" + eventId + " artwork=" + v.getArtworkId() + " v" + versionNo + " " + original, Web.ip(req));
            Web.flash(req, "ok", "Uploaded \"" + title + "\" as version " + versionNo + ". "
                    + ("PENDING".equals(v.getApprovalStatus()) ? "It is waiting for approval at L" + v.getCurrentLevel() + "."
                                                               : "It is now Ready to Print."));
            resp.sendRedirect(back);

        } catch (IllegalArgumentException e) {
            Web.flash(req, "err", e.getMessage());
            resp.sendRedirect(back);
        } catch (IllegalStateException e) {
            // Thrown by Tomcat when the multipart size limit is exceeded
            LOG.log(Level.INFO, "Upload rejected", e);
            Web.flash(req, "err", "Upload failed: file too large or invalid.");
            resp.sendRedirect(back);
        } catch (SQLException | NoSuchAlgorithmException e) {
            LOG.log(Level.SEVERE, "Upload failed", e);
            Web.flash(req, "err", "Upload failed. Please try again.");
            resp.sendRedirect(back);
        } finally {
            if (tmp != null) Files.deleteIfExists(tmp);
            if (finalPath != null) Files.deleteIfExists(finalPath); // DB insert failed → remove orphan file
        }
    }
}
