package com.placementx.controller;

import com.placementx.config.DBConnection;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet("/api/login")
public class LoginServlet extends HttpServlet {
    private static final Logger LOGGER = Logger.getLogger(LoginServlet.class.getName());

    private void setCorsHeaders(HttpServletResponse resp) {
        resp.setHeader("Access-Control-Allow-Origin", "*");
        resp.setHeader("Access-Control-Allow-Methods", "GET, POST, OPTIONS, DELETE, PUT");
        resp.setHeader("Access-Control-Allow-Headers", "Content-Type, Authorization");
    }

    @Override
    protected void doOptions(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        setCorsHeaders(resp);
        resp.setStatus(HttpServletResponse.SC_OK);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        setCorsHeaders(resp);
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        PrintWriter out = resp.getWriter();

        String username = trim(req.getParameter("username"));
        String password = req.getParameter("password");
        String role = trim(req.getParameter("role"));
        if (role == null || role.isEmpty()) {
            role = trim(req.getParameter("roleType"));
        }
        // Preserve password text exactly. The seed format is plain text, and
        // trimming password content can turn a valid credential into a mismatch.
        password = password == null ? null : password;

        if (username == null || username.isEmpty() || password == null || password.isEmpty()) {
            LOGGER.warning("Login rejected: username or password is missing");
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.print("{\"status\":\"ERROR\",\"code\":\"MISSING_CREDENTIALS\",\"message\":\"Username and password are required.\"}");
            return;
        }
        if (role == null || role.isEmpty()) {
            LOGGER.warning("Login rejected for " + username + ": portal role is missing");
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.print("{\"status\":\"ERROR\",\"code\":\"MISSING_ROLE\",\"message\":\"Portal role is required.\"}");
            return;
        }

        try (Connection con = DBConnection.getConnection()) {
            String sql = "SELECT COALESCE(p.name, u.user_name) AS user_name, " +
                    "u.role_id, u.user_password, p.department, p.cgpa " +
                    "FROM users u LEFT JOIN student_profiles p ON p.user_email = u.user_email " +
                    "WHERE LOWER(u.user_email) = LOWER(?) OR CAST(u.user_id AS VARCHAR) = ?";
            try (PreparedStatement stmt = con.prepareStatement(sql)) {
                stmt.setString(1, username);
                stmt.setString(2, username);
                try (ResultSet rs = stmt.executeQuery()) {
                    if (rs.next()) {
                        String storedPassword = rs.getString("user_password");
                        boolean storedPasswordIsHash = storedPassword != null
                                && (storedPassword.startsWith("$2a$")
                                    || storedPassword.startsWith("$2b$")
                                    || storedPassword.startsWith("$2y$")
                                    || storedPassword.startsWith("$argon2"));
                        boolean passwordMatches = storedPassword != null
                                && !storedPasswordIsHash
                                && storedPassword.equals(password);
                        LOGGER.warning("Login password comparison for " + username
                                + ": userFound=true, format=" + (storedPasswordIsHash ? "HASH" : "PLAIN_TEXT")
                                + ", storedLength=" + (storedPassword == null ? 0 : storedPassword.length())
                                + ", submittedLength=" + (password == null ? 0 : password.length())
                                + ", exactMatch=" + passwordMatches);
                        if (!passwordMatches) {
                            LOGGER.warning("Login password mismatch for " + username
                                    + ": plain-text exact comparison failed");
                            resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                            out.print("{\"status\":\"ERROR\",\"code\":\"INVALID_CREDENTIALS\",\"message\":\"Invalid username or password: wrong password.\"}");
                            return;
                        }
                        int roleId = rs.getInt("role_id");
                        String actualRole = roleName(roleId);
                        String requestedRole = normalizeRole(role);
                        if (!actualRole.equalsIgnoreCase(requestedRole)) {
                            LOGGER.warning("Login role mismatch for " + username + ": selected=" + role
                                    + ", actual=" + actualRole);
                            resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
                            out.print("{\"status\":\"ERROR\",\"code\":\"ROLE_MISMATCH\",\"message\":\"This account is not authorized for the selected portal. Actual role: "
                                    + escapeJson(actualRole) + "\"}");
                            return;
                        }
                        out.print("{\"status\":\"SUCCESS\",\"username\":\"" + escapeJson(username)
                                + "\",\"user_name\":\"" + escapeJson(rs.getString("user_name"))
                                + "\",\"role\":\"" + actualRole
                                + "\",\"dept\":\"" + escapeJson(rs.getString("department"))
                                + "\",\"cgpa\":\"" + escapeJson(rs.getString("cgpa")) + "\"}");
                    } else {
                        LOGGER.warning("Login rejected: user not found for " + username);
                        resp.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                        out.print("{\"status\":\"ERROR\",\"code\":\"INVALID_CREDENTIALS\",\"message\":\"Invalid username or password: user not found.\"}");
                    }
                }
            }
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Login SQL/database failure for " + username, e);
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            out.print("{\"status\":\"ERROR\",\"code\":\"DATABASE_ERROR\",\"message\":\"Unable to authenticate against PostgreSQL: "
                    + escapeJson(e.getMessage()) + "\"}");
        }
    }

    private String trim(String value) {
        return value == null ? null : value.trim();
    }

    private String normalizeRole(String role) {
        if (role == null) return "";
        String normalized = role.trim().toUpperCase().replace('-', '_').replace(' ', '_');
        if (normalized.equals("TPO") || normalized.equals("PLACEMENT_OFFICER")) return "TPO_ADMIN";
        return normalized;
    }

    private String roleName(int roleId) {
        if (roleId == 1) return "STUDENT";
        if (roleId == 2) return "TPO_ADMIN";
        if (roleId == 3) return "RECRUITER";
        if (roleId == 4) return "MANAGEMENT";
        return "UNKNOWN";
    }

    private String escapeJson(String value) {
        if (value == null) return "";
        return value.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t");
    }
}