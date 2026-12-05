package com.eventprints.security;

import com.eventprints.util.AppConfig;
import com.eventprints.util.DB;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.Statement;
import java.util.logging.Logger;

/** Checks config, creates the upload folder and applies schema.sql (CREATE TABLE IF NOT EXISTS) at startup. */
@WebListener
public class AppStartup implements ServletContextListener {

    private static final Logger LOG = Logger.getLogger(AppStartup.class.getName());

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        AppConfig.ssoSecret(); // fail fast if missing/short
        try {
            Files.createDirectories(AppConfig.uploadDir());
            DB.init();
            try (InputStream in = AppStartup.class.getResourceAsStream("/schema.sql");
                 Connection c = DB.get(); Statement st = c.createStatement()) {
                String sql = new String(in.readAllBytes(), StandardCharsets.UTF_8);
                StringBuilder clean = new StringBuilder();
                for (String line : sql.split("\n")) {
                    if (!line.trim().startsWith("--")) clean.append(line).append('\n');
                }
                for (String stmt : clean.toString().split(";")) {
                    if (!stmt.isBlank()) st.execute(stmt);
                }
            }
            LOG.info("EventPrints started. Upload dir: " + AppConfig.uploadDir());
        } catch (Exception e) {
            throw new IllegalStateException("EventPrints startup failed: " + e.getMessage(), e);
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        DB.close();
    }
}
