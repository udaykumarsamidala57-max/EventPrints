package com.eventprints.servlet;

import com.eventprints.dao.EventDAO;
import com.eventprints.util.AppConfig;
import com.eventprints.util.Web;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.sql.SQLException;

/** Event list with search and status filter. */
@WebServlet(urlPatterns = {"", "/events"})
public class EventsServlet extends HttpServlet {

    private final EventDAO eventDAO = new EventDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String q;
        try {
            q = Web.text(req, "q", 100);
        } catch (IllegalArgumentException e) {
            q = null;
        }
        String status = req.getParameter("status");
        if (status == null) status = "ACTIVE";
        String dbStatus = switch (status) {
            case "ARCHIVED" -> "ARCHIVED";
            case "ALL" -> null;
            default -> { status = "ACTIVE"; yield "ACTIVE"; }
        };
        try {
            java.util.List<com.eventprints.bean.Event> list = eventDAO.list(q, dbStatus);
            com.eventprints.bean.SessionUser u = Web.user(req);
            if (!u.isSeesAllEvents()) {
                java.util.Set<Integer> mine = new com.eventprints.dao.FlowDAO().eventIdsFor(u.getUsername());
                list.removeIf(e -> !mine.contains(e.getId()));
            }
            req.setAttribute("events", list);
        } catch (SQLException e) {
            throw new ServletException("Could not load events", e);
        }
        req.setAttribute("q", q);
        req.setAttribute("status", status);
        req.setAttribute("officeCentralUrl", AppConfig.officeCentralUrl());
        req.getRequestDispatcher("/WEB-INF/jsp/events.jsp").forward(req, resp);
    }
}
