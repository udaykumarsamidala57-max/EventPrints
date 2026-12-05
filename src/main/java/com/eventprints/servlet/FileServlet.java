package com.eventprints.servlet;

import com.eventprints.bean.ArtworkVersion;
import com.eventprints.bean.SessionUser;
import com.eventprints.dao.ArtworkDAO;
import com.eventprints.dao.AuditDAO;
import com.eventprints.util.AppConfig;
import com.eventprints.util.Web;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;

/** GET /file?v=<versionId>&mode=view|download */
@WebServlet("/file")
public class FileServlet extends HttpServlet {

    private final ArtworkDAO artworkDAO = new ArtworkDAO();
    private final AuditDAO audit = new AuditDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser u = Web.user(req);
        Integer vid = Web.intParam(req, "v");
        ArtworkVersion v;
        try {
            v = vid == null ? null : artworkDAO.getVersion(vid);
        } catch (SQLException e) {
            throw new ServletException("Could not load file", e);
        }
        try {
            if (v != null && !com.eventprints.util.EventAccess.canSee(u, artworkDAO.eventOfVersion(v.getId()))) v = null;
        } catch (SQLException e) {
            throw new ServletException("Could not load file", e);
        }
        if (v == null || (v.isDeleted() && !u.isGlobal())) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND, "File not found");
            return;
        }

        Path dir = AppConfig.uploadDir();
        Path file = dir.resolve(v.getStoredName()).normalize();
        if (!file.startsWith(dir) || !Files.isRegularFile(file)) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND, "File missing on server");
            return;
        }

        boolean inline = "view".equals(req.getParameter("mode")) && v.isPreviewable();
        String prefix = v.statusPrefix();          // PENDING / APPROVED / REJECTED / REMOVED, none when no approval needed
        String name = (prefix == null ? "" : prefix + "_") + "v" + v.getVersionNo() + "_" + v.getOriginalName();
        String encoded = URLEncoder.encode(name, StandardCharsets.UTF_8).replace("+", "%20");
        String ascii = name.replaceAll("[^A-Za-z0-9._ -]", "_");

        resp.setContentType(v.getContentType());
        resp.setContentLengthLong(Files.size(file));
        resp.setHeader("Content-Disposition", (inline ? "inline" : "attachment")
                + "; filename=\"" + ascii + "\"; filename*=UTF-8''" + encoded);
        resp.setHeader("Cache-Control", "private, no-store");
        if (inline) resp.setHeader("Content-Security-Policy", "sandbox; default-src 'none'; img-src 'self'; object-src 'self'");

        if (!inline) {
            audit.log(u.getUsername(), "DOWNLOAD", "VERSION", (long) v.getId(),
                    "artwork=" + v.getArtworkId() + " v" + v.getVersionNo(), Web.ip(req));
        }
        Files.copy(file, resp.getOutputStream());
    }
}
