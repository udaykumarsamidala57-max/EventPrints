package com.eventprints.security;

import com.eventprints.util.AppConfig;
import com.eventprints.util.Web;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

/** Adds security headers to every response and requires an SSO session for all pages except /sso and /assets. */
@WebFilter(urlPatterns = "/*")
public class AuthFilter implements Filter {

    @Override
    public void doFilter(ServletRequest sreq, ServletResponse sresp, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) sreq;
        HttpServletResponse resp = (HttpServletResponse) sresp;

        resp.setHeader("X-Content-Type-Options", "nosniff");
        resp.setHeader("X-Frame-Options", "DENY");
        // no-referrer: the SSO token is in the /sso URL and must never leak via Referer
        resp.setHeader("Referrer-Policy", "no-referrer");
        resp.setHeader("Content-Security-Policy",
                "default-src 'self'; img-src 'self' data:; style-src 'self'; script-src 'self'; "
              + "object-src 'none'; frame-ancestors 'none'; base-uri 'self'; form-action 'self'");

        String path = req.getRequestURI().substring(req.getContextPath().length());
        if (path.equals("/sso/login") || path.equals("/health") || path.startsWith("/assets/")) {
            chain.doFilter(req, resp);
            return;
        }

        if (Web.user(req) == null) {
            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            req.setAttribute("officeCentralUrl", AppConfig.officeCentralUrl());
            req.getRequestDispatcher("/WEB-INF/jsp/login-required.jsp").forward(req, resp);
            return;
        }
        resp.setHeader("Cache-Control", "no-store");
        chain.doFilter(req, resp);
    }
}
