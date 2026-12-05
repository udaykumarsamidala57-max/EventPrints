package com.eventprints.servlet;

import com.eventprints.bean.DirectoryUser;
import com.eventprints.bean.Event;
import com.eventprints.bean.FlowApprover;
import com.eventprints.bean.SessionUser;
import com.eventprints.dao.AuditDAO;
import com.eventprints.dao.EventDAO;
import com.eventprints.dao.FlowDAO;
import com.eventprints.dao.UserDirectoryDAO;
import com.eventprints.util.AppConfig;
import com.eventprints.util.Web;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.sql.SQLException;
import java.util.List;
import java.util.SortedMap;

/**
 * Settings (Global users only).
 * GET  /settings              events with their approval flow summary
 * GET  /settings?event=ID     approval flow of one event: levels L1, L2 ... with approvers
 * POST /settings              action=add (event, level, username) | remove (event, id)
 */
@WebServlet("/settings")
public class SettingsServlet extends HttpServlet {

    private static final int MAX_LEVELS = 10;

    private final EventDAO eventDAO = new EventDAO();
    private final FlowDAO flowDAO = new FlowDAO();
    private final UserDirectoryDAO users = new UserDirectoryDAO();
    private final AuditDAO audit = new AuditDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser u = Web.user(req);
        if (!u.isGlobal()) { Web.forbidden(resp, "Only Global users can open Settings"); return; }
        req.setAttribute("officeCentralUrl", AppConfig.officeCentralUrl());
        try {
            Integer eventId = Web.intParam(req, "event");
            if (eventId == null) {
                req.setAttribute("events", eventDAO.list(null, null));
                req.setAttribute("summary", flowDAO.summary());
                req.getRequestDispatcher("/WEB-INF/jsp/settings.jsp").forward(req, resp);
                return;
            }
            Event e = eventDAO.get(eventId);
            if (e == null) { resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Event not found"); return; }
            SortedMap<Integer, List<FlowApprover>> flow = flowDAO.byLevel(eventId);
            int next = flow.isEmpty() ? 1 : flow.lastKey() + 1;
            req.setAttribute("event", e);
            req.setAttribute("flow", flow);
            req.setAttribute("nextLevel", next);
            req.setAttribute("maxLevels", MAX_LEVELS);
            req.setAttribute("users", users.all());
            req.getRequestDispatcher("/WEB-INF/jsp/flow.jsp").forward(req, resp);
        } catch (SQLException ex) {
            throw new ServletException("Could not load settings", ex);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (!Web.csrfOk(req)) { Web.forbidden(resp, "Invalid request (CSRF)"); return; }
        SessionUser u = Web.user(req);
        if (!u.isGlobal()) { Web.forbidden(resp, "Only Global users can change Settings"); return; }
        Integer eventId = Web.intParam(req, "event");
        if (eventId == null) { resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "Event missing"); return; }
        String back = req.getContextPath() + "/settings?event=" + eventId;
        try {
            if (eventDAO.get(eventId) == null) { resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Event not found"); return; }
            String action = req.getParameter("action");
            if ("add".equals(action)) {
                Integer level = Web.intParam(req, "level");
                DirectoryUser du = users.find(req.getParameter("username"));
                SortedMap<Integer, List<FlowApprover>> flow = flowDAO.byLevel(eventId);
                int next = flow.isEmpty() ? 1 : flow.lastKey() + 1;
                if (level == null || level < 1 || level > next || level > MAX_LEVELS) {
                    Web.flash(req, "err", "Choose a level.");
                } else if (du == null) {
                    Web.flash(req, "err", "Choose a person from the list (active Office Central or PHRMS login).");
                } else if (!flowDAO.add(eventId, level, du, u.getUsername())) {
                    Web.flash(req, "err", du.name() + " is already an approver at L" + level + ".");
                } else {
                    int moved = flowDAO.realignPending(eventId);
                    audit.log(u.getUsername(), "FLOW_ADD", "EVENT", (long) eventId, "L" + level + " " + du.username(), Web.ip(req));
                    Web.flash(req, "ok", du.name() + " added as approver at L" + level + "."
                            + (moved > 0 ? " " + moved + " waiting item(s) moved." : ""));
                }
            } else if ("remove".equals(action)) {
                Integer id = Web.intParam(req, "id");
                FlowApprover f = id == null ? null : flowDAO.remove(id, eventId);
                if (f == null) {
                    Web.flash(req, "err", "Approver not found.");
                } else {
                    int moved = flowDAO.realignPending(eventId);
                    audit.log(u.getUsername(), "FLOW_REMOVE", "EVENT", (long) eventId, "L" + f.getLevelNo() + " " + f.getUsername(), Web.ip(req));
                    Web.flash(req, "ok", f.getDisplayName() + " removed from L" + f.getLevelNo() + "."
                            + (moved > 0 ? " " + moved + " waiting item(s) moved to the next level." : ""));
                }
            } else {
                resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid request");
                return;
            }
            resp.sendRedirect(back);
        } catch (SQLException ex) {
            throw new ServletException("Could not save the approval flow", ex);
        }
    }
}
