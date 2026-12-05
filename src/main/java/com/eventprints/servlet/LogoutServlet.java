package com.eventprints.servlet;

import com.eventprints.util.AppConfig;
import com.eventprints.util.Web;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

import java.io.IOException;

@WebServlet("/logout")
public class LogoutServlet extends HttpServlet {

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        if (!Web.csrfOk(req)) {
            Web.forbidden(resp, "Invalid request");
            return;
        }
        HttpSession s = req.getSession(false);
        if (s != null) s.invalidate();
        String oc = AppConfig.officeCentralUrl();
        resp.sendRedirect("#".equals(oc) ? req.getContextPath() + "/events" : oc);
    }
}
