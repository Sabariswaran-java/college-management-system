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

@WebServlet("/api/users")
public class UserServlet extends HttpServlet {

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
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        setCorsHeaders(resp);
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        PrintWriter out = resp.getWriter();

        try (Connection con = DBConnection.getConnection()) {
            String sql = "SELECT u.user_id, COALESCE(p.name, u.user_name) AS user_name, " +
                    "u.user_email, u.user_password, u.role_id, p.department, p.cgpa, " +
                    "u.register_number, u.batch_year, u.company_name " +
                    "FROM users u LEFT JOIN student_profiles p ON p.user_email = u.user_email " +
                    "ORDER BY u.user_id ASC";
            try (PreparedStatement stmt = con.prepareStatement(sql);
                 ResultSet rs = stmt.executeQuery()) {
                StringBuilder json = new StringBuilder("[");
                boolean first = true;
                while (rs.next()) {
                    if (!first) json.append(",");
                    first = false;
                    int roleId = rs.getInt("role_id");
                    String roleName = roleName(roleId);
                    json.append("{\"user_id\":").append(rs.getInt("user_id"))
                            .append(",\"user_name\":\"").append(escapeJson(rs.getString("user_name")))
                            .append("\",\"user_email\":\"").append(escapeJson(rs.getString("user_email")))
                            .append("\",\"role_id\":").append(roleId)
                            .append(",\"role_name\":\"").append(roleName)
                            .append("\",\"dept\":\"").append(escapeJson(rs.getString("department")))
                            .append("\",\"cgpa\":\"").append(escapeJson(rs.getString("cgpa")))
                            .append("\",\"password\":\"").append(escapeJson(rs.getString("user_password")))
                            .append("\",\"assignedPassword\":\"").append(escapeJson(rs.getString("user_password")))
                            .append("\",\"register_number\":\"").append(escapeJson(rs.getString("register_number")))
                            .append("\",\"roll_number\":\"").append(escapeJson(rs.getString("register_number")))
                            .append("\",\"batch_year\":\"").append(escapeJson(rs.getString("batch_year")))
                            .append("\",\"company_name\":\"").append(escapeJson(rs.getString("company_name")))
                            .append("\"}");
                }
                json.append("]");
                out.print(json.toString());
            }
        } catch (Exception e) {
            e.printStackTrace();
            resp.setStatus(500);
            out.print("{\"status\":\"ERROR\",\"message\":\"Unable to load users from PostgreSQL\"}");
        }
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