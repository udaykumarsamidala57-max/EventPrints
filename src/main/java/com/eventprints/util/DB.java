package com.eventprints.util;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.Connection;
import java.sql.SQLException;

/** Single pooled DataSource for the app. */
public final class DB {

    private static volatile HikariDataSource ds;

    private DB() {}

    public static synchronized void init() {
        if (ds != null) return;
        HikariConfig cfg = new HikariConfig();
        cfg.setJdbcUrl(AppConfig.dbUrl());
        cfg.setUsername(AppConfig.dbUser());
        cfg.setPassword(AppConfig.dbPass());
        cfg.setDriverClassName("com.mysql.cj.jdbc.Driver");
        cfg.setMaximumPoolSize(8);
        cfg.setPoolName("EventPrintsPool");
        cfg.addDataSourceProperty("cachePrepStmts", "true");
        cfg.addDataSourceProperty("useServerPrepStmts", "true");
        ds = new HikariDataSource(cfg);
    }

    public static Connection get() throws SQLException {
        if (ds == null) init();
        return ds.getConnection();
    }

    public static synchronized void close() {
        if (ds != null) {
            ds.close();
            ds = null;
        }
    }
}
