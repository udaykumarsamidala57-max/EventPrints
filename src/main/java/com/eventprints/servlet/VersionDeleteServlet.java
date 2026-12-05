package com.eventprints.servlet;

import com.eventprints.bean.Artwork;
import com.eventprints.bean.ArtworkVersion;
import com.eventprints.bean.SessionUser;
import com.eventprints.dao.ArtworkDAO;
import com.eventprints.dao.AuditDAO;
import com.eventprints.util.Web;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.sql.SQLException;

/**
 * POST /version/delete  (GLOBAL only). Soft delete: the file is kept and the audit trail stays;
 * the previous version becomes Ready to Print. Use it when a wrong file was uploaded.
 */
@WebServlet("/version/delete")
public class VersionDeleteServlet extends HttpServlet {

    private final ArtworkDAO artworkDAO = new ArtworkDAO();
    private final AuditDAO audit = new AuditDAO();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (!Web.csrfOk(req)) { Web.forbidden(resp, "Invalid request (CSRF)"); return; }
        SessionUser u = Web.user(req);
        if (!u.isGlobal()) { Web.forbidden(resp, "Only Global users can remove versions"); return; }

        Integer vid = Web.intParam(req, "v");
        try {
            ArtworkVersion v = vid == null ? null : artworkDAO.getVersion(vid);
            Artwork a = v == null ? null : artworkDAO.get(v.getArtworkId());
            if (a == null) { resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Version not found"); return; }

            String reason = Web.text(req, "reason", 300);
            if (reason == null) {
                Web.flash(req, "err", "Please give a reason for removing the version.");
            } else if (artworkDAO.softDeleteVersion(vid, u.getUsername())) {
                audit.log(u.getUsername(), "VERSION_REMOVE", "VERSION", (long) vid,
                        a.getTitle() + " v" + v.getVersionNo() + " reason: " + reason, Web.ip(req));
                Web.flash(req, "ok", "Version " + v.getVersionNo() + " of \"" + a.getTitle() + "\" removed.");
            }
            resp.sendRedirect(req.getContextPath() + "/event?id=" + a.getEventId() + "#art-" + a.getId());
        } catch (IllegalArgumentException e) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, e.getMessage());
        } catch (SQLException e) {
            throw new ServletException("Could not remove version", e);
        }
    }
}
