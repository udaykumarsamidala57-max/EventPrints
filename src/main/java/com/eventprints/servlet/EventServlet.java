package com.eventprints.servlet;

import com.eventprints.bean.Artwork;
import com.eventprints.bean.Event;
import com.eventprints.bean.SessionUser;
import com.eventprints.dao.ArtworkDAO;
import com.eventprints.dao.AuditDAO;
import com.eventprints.dao.EventDAO;
import com.eventprints.util.AppConfig;
import com.eventprints.util.Web;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * GET  /event?id=      event page: Ready-to-Print list + all artworks with version history
 * GET  /event?new=1    create form (GLOBAL)       GET /event?id=&edit=1  edit form (GLOBAL)
 * POST /event          action=save | archive | activate (GLOBAL)
 */
@WebServlet("/event")
public class EventServlet extends HttpServlet {

    private final EventDAO eventDAO = new EventDAO();
    private final ArtworkDAO artworkDAO = new ArtworkDAO();
    private final AuditDAO audit = new AuditDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SessionUser u = Web.user(req);
        req.setAttribute("officeCentralUrl", AppConfig.officeCentralUrl());
        try {
            if (req.getParameter("new") != null) {
                if (!u.isGlobal()) { Web.forbidden(resp, "Only Global users can create events"); return; }
                req.setAttribute("event", new Event());
                req.getRequestDispatcher("/WEB-INF/jsp/event-form.jsp").forward(req, resp);
                return;
            }
            Integer id = Web.intParam(req, "id");
            Event e = id == null ? null : eventDAO.get(id);
            if (e == null || !com.eventprints.util.EventAccess.canSee(u, id)) {
                resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Event not found");
                return;
            }
            req.setAttribute("event", e);

            if (req.getParameter("edit") != null) {
                if (!u.isGlobal()) { Web.forbidden(resp, "Only Global users can edit events"); return; }
                req.getRequestDispatcher("/WEB-INF/jsp/event-form.jsp").forward(req, resp);
                return;
            }

            List<Artwork> artworks = artworkDAO.listByEvent(id);
            java.util.SortedMap<Integer, List<com.eventprints.bean.FlowApprover>> flow = new com.eventprints.dao.FlowDAO().byLevel(id);
            java.util.Map<Integer, List<com.eventprints.bean.Approval>> trail = new com.eventprints.dao.ApprovalDAO().trailForEvent(id);
            for (Artwork a : artworks) {
                for (com.eventprints.bean.ArtworkVersion v : a.getVersions()) {
                    v.setApprovals(trail.getOrDefault(v.getId(), List.of()));
                    v.setLevelsTotal(flow.size());
                    if (v.isPending() && "ACTIVE".equals(e.getStatus()) && u.isGlobal()) {
                        v.setMyTurn(true);
                        v.setCanBypass(true);
                    }
                    if (v.isPending() && "ACTIVE".equals(e.getStatus()) && flow.containsKey(v.getCurrentLevel())) {
                        for (com.eventprints.bean.FlowApprover f : flow.get(v.getCurrentLevel())) {
                            if (f.getUsername().equals(u.getUsername())) v.setMyTurn(true);
                        }
                    }
                }
            }
            req.setAttribute("flow", flow);
            int pending = 0, versions = 0;
            for (Artwork a : artworks) {
                for (com.eventprints.bean.ArtworkVersion v : a.getVersions()) {
                    if (v.isDeleted()) continue;
                    versions++;
                    if (v.isPending()) pending++;
                }
            }
            req.setAttribute("statPending", pending);
            req.setAttribute("statVersions", versions);
            List<Artwork> ready = new ArrayList<>();
            for (Artwork a : artworks) if (a.getLatest() != null) ready.add(a);
            req.setAttribute("artworks", artworks);
            req.setAttribute("ready", ready);
            req.getRequestDispatcher("/WEB-INF/jsp/event.jsp").forward(req, resp);
        } catch (SQLException ex) {
            throw new ServletException("Could not load event", ex);
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        if (!Web.csrfOk(req)) { Web.forbidden(resp, "Invalid request (CSRF)"); return; }
        SessionUser u = Web.user(req);
        if (!u.isGlobal()) { Web.forbidden(resp, "Only Global users can change events"); return; }

        String action = req.getParameter("action");
        Integer id = Web.intParam(req, "id");
        try {
            if ("archive".equals(action) || "activate".equals(action)) {
                String st = "archive".equals(action) ? "ARCHIVED" : "ACTIVE";
                if (id == null || !eventDAO.setStatus(id, st, u.getUsername())) {
                    resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Event not found");
                    return;
                }
                audit.log(u.getUsername(), "EVENT_" + st, "EVENT", (long) id, null, Web.ip(req));
                Web.flash(req, "ok", "archive".equals(action) ? "Event archived." : "Event re-activated.");
                resp.sendRedirect(req.getContextPath() + "/event?id=" + id);
                return;
            }

            Event e = new Event();
            e.setId(id == null ? 0 : id);
            try {
                e.setName(Web.text(req, "name", 150));
                e.setVenue(Web.text(req, "venue", 150));
                e.setDescription(Web.text(req, "description", 1000));
                String d = Web.text(req, "eventDate", 10);
                e.setEventDate(d == null ? null : LocalDate.parse(d));
                if (e.getName() == null) throw new IllegalArgumentException("Event name is required");
            } catch (IllegalArgumentException | DateTimeParseException ex) {
                req.setAttribute("error", ex instanceof DateTimeParseException ? "Invalid event date" : ex.getMessage());
                req.setAttribute("event", e);
                req.setAttribute("officeCentralUrl", AppConfig.officeCentralUrl());
                req.getRequestDispatcher("/WEB-INF/jsp/event-form.jsp").forward(req, resp);
                return;
            }

            if (id == null) {
                int newId = eventDAO.insert(e, u.getUsername());
                audit.log(u.getUsername(), "EVENT_CREATE", "EVENT", (long) newId, e.getName(), Web.ip(req));
                Web.flash(req, "ok", "Event created. Now upload its posters and certificates.");
                resp.sendRedirect(req.getContextPath() + "/event?id=" + newId);
            } else {
                if (!eventDAO.update(e, u.getUsername())) {
                    resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Event not found");
                    return;
                }
                audit.log(u.getUsername(), "EVENT_UPDATE", "EVENT", (long) id, e.getName(), Web.ip(req));
                Web.flash(req, "ok", "Event updated.");
                resp.sendRedirect(req.getContextPath() + "/event?id=" + id);
            }
        } catch (SQLException ex) {
            throw new ServletException("Could not save event", ex);
        }
    }
}
