package com.placementx.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {
    private static final String URL = setting("PLACEMENT_DB_URL", "jdbc:postgresql://localhost:5432/placementx_db");
    private static final String USER = setting("PLACEMENT_DB_USER", "postgres");

    public static Connection getConnection() throws SQLException {
        String password = System.getenv("PLACEMENT_DB_PASSWORD");
        if (password == null || password.isEmpty()) {
            throw new SQLException("PLACEMENT_DB_PASSWORD must be configured for Tomcat.");
        }
        try {
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("PostgreSQL JDBC driver is unavailable to Tomcat.", e);
        }
        return DriverManager.getConnection(URL, USER, password);
    }

    private static String setting(String name, String fallback) {
        String value = System.getenv(name);
        return value == null || value.trim().isEmpty() ? fallback : value.trim();
    }
}