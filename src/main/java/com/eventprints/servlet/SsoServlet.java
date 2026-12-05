package com.eventprints.servlet;

import com.eventprints.dao.AuditDAO;
import com.eventprints.dao.NonceDAO;
import com.eventprints.security.SsoToken;
import com.eventprints.util.AppConfig;
import com.eventprints.util.Web;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Entry point from Office Central: PInventory /eventprints/sso auto-posts the ticket to /sso/login. */
@WebServlet("/sso/login")
public class SsoServlet extends HttpServlet {

    private static final Logger LOG = Logger.getLogger(SsoServlet.class.getName());
    private final NonceDAO nonceDAO = new NonceDAO();
    private final AuditDAO audit = new AuditDAO();

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        SsoToken.Claims claims;
        try {
            claims = SsoToken.verify(req.getParameter("token"), AppConfig.ssoSecret(), Instant.now().getEpochSecond());
            LocalDateTime nonceExpiry = LocalDateTime.ofInstant(
                    Instant.ofEpochSecond(claims.expEpochSec() + 60), AppConfig.IST);
            if (!nonceDAO.consume(claims.nonce(), nonceExpiry)) {
                throw new SecurityException("Link already used");
            }
            if (!claims.user().isSeesAllEvents()
                    && new com.eventprints.dao.FlowDAO().eventIdsFor(claims.user().getUsername()).isEmpty()) {
                throw new SecurityException("Not in any approval flow");
            }
        } catch (SecurityException e) {
            LOG.warning("SSO rejected from " + Web.ip(req) + ": " + e.getMessage());
            req.setAttribute("officeCentralUrl", AppConfig.officeCentralUrl());
            req.setAttribute("ssoError", "Your sign-in link is invalid or has expired. Please open EventPrints again from Office Central.");
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            req.getRequestDispatcher("/WEB-INF/jsp/login-required.jsp").forward(req, resp);
            return;
        } catch (SQLException e) {
            LOG.log(Level.SEVERE, "SSO DB error", e);
            throw new ServletException("Sign-in failed. Please try again.");
        }

        // Prevent session fixation: always start a fresh session
        HttpSession old = req.getSession(false);
        if (old != null) old.invalidate();
        HttpSession s = req.getSession(true);
        s.setAttribute(Web.USER_ATTR, claims.user());
        s.setAttribute(Web.CSRF_ATTR, Web.newToken(32));

        audit.log(claims.user().getUsername(), "LOGIN", "USER", null, "role=" + claims.user().getRole(), Web.ip(req));
        resp.sendRedirect(req.getContextPath() + (claims.user().isSeesAllEvents() ? "/events" : "/approvals"));
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("officeCentralUrl", AppConfig.officeCentralUrl());
        req.getRequestDispatcher("/WEB-INF/jsp/login-required.jsp").forward(req, resp);
    }
}
