package com.eventprints.servlet;

import com.eventprints.bean.SessionUser;
import com.eventprints.dao.ApprovalDAO;
import com.eventprints.dao.ArtworkDAO;
import com.eventprints.dao.AuditDAO;
import com.eventprints.util.AppConfig;
import com.eventprints.util.Web;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.sql.SQLException;

/**
 * GET  /approvals   items waiting for the signed-in user's approval (any event where they are in the flow)
 * POST /approvals   action=approve|reject, v=versionId, remarks (required to reject), back=event id (optional)
 */
@WebServlet("/approvals")
public class ApprovalServlet extends HttpServlet {

    private final ApprovalDAO approvalDAO = new ApprovalDAO();
    private final ArtworkDAO artworkDAO = new ArtworkDAO();
    private final AuditDAO audit = new AuditDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            req.setAttribute("items", approvalDAO.pendingFor(Web.user(req).getUsername(), Web.user(req).isGlobal()));
        } catch (SQLException e) {
            throw new ServletException("Could not load approvals", e);
        }
        req.setAttribute("officeCentralUrl", AppConfig.officeCentralUrl());
        req.getRequestDispatcher("/WEB-INF/jsp/approvals.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (!Web.csrfOk(req)) { Web.forbidden(resp, "Invalid request (CSRF)"); return; }
        SessionUser u = Web.user(req);
        String action = req.getParameter("action");
        Integer vid = Web.intParam(req, "v");
        Integer back = Web.intParam(req, "back");
        String target = req.getContextPath() + (back != null ? "/event?id=" + back : "/approvals");
        if (vid == null || !("approve".equals(action) || "reject".equals(action))) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid request");
            return;
        }
        try {
            String remarks;
            try {
                remarks = Web.text(req, "remarks", 500);
            } catch (IllegalArgumentException e) {
                Web.flash(req, "err", e.getMessage());
                resp.sendRedirect(target);
                return;
            }
            boolean approve = "approve".equals(action);
            if (!approve && remarks == null) {
                Web.flash(req, "err", "Please write why you are rejecting, so the uploader can correct it.");
                resp.sendRedirect(target);
                return;
            }
            ApprovalDAO.Result r = approvalDAO.act(vid, u.getUsername(), u.getDisplayName(), approve, remarks, u.isGlobal());
            if (r.ok()) {
                Integer ev = artworkDAO.eventOfVersion(vid);
                audit.log(u.getUsername(), approve ? (u.isGlobal() ? "VERSION_APPROVE_GLOBAL" : "VERSION_APPROVE") : "VERSION_REJECT", "VERSION", (long) vid,
                        "event=" + ev + " -> " + r.newStatus() + (r.newLevel() != null ? " L" + r.newLevel() : "")
                                + (remarks != null ? " : " + remarks : ""), Web.ip(req));
            }
            Web.flash(req, r.ok() ? "ok" : "err", r.message());
            resp.sendRedirect(target);
        } catch (SQLException e) {
            throw new ServletException("Could not save the approval", e);
        }
    }
}
