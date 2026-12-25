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

@WebServlet(urlPatterns = {"/api/students", "/api/profile"})
public class StudentServlet extends HttpServlet {

    private void setCorsHeaders(HttpServletResponse resp) {
        resp.setHeader("Access-Control-Allow-Origin", "*");
        resp.setHeader("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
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
        StringBuilder json = new StringBuilder("[");

        try (Connection con = DBConnection.getConnection()) {
            try (PreparedStatement stmt = con.prepareStatement(
                    "SELECT id, roll_number, name, department, cgpa, email, placement_status FROM students ORDER BY id DESC");
                 ResultSet rs = stmt.executeQuery()) {
                boolean first = true;
                while (rs.next()) {
                    if (!first) json.append(",");
                    first = false;
                    json.append("{\"id\":").append(rs.getInt("id"))
                            .append(",\"rollNumber\":\"").append(escapeJson(rs.getString("roll_number")))
                            .append("\",\"name\":\"").append(escapeJson(rs.getString("name")))
                            .append("\",\"department\":\"").append(escapeJson(rs.getString("department")))
                            .append("\",\"cgpa\":\"").append(escapeJson(rs.getString("cgpa")))
                            .append("\",\"email\":\"").append(escapeJson(rs.getString("email")))
                            .append("\",\"status\":\"").append(escapeJson(rs.getString("placement_status"))).append("\"}");
                }
            }
            json.append("]");
            out.print(json.toString());
        } catch (Exception e) {
            e.printStackTrace();
            resp.setStatus(500);
            out.print("{\"status\":\"ERROR\",\"message\":\"Unable to load student profiles from PostgreSQL\"}");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        setCorsHeaders(resp);
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        PrintWriter out = resp.getWriter();
        String email = req.getParameter("username");
        String name = req.getParameter("name");
        String department = req.getParameter("dept");
        String cgpaValue = req.getParameter("cgpa");

        if (email == null || email.trim().isEmpty() || name == null || name.trim().isEmpty()
                || department == null || department.trim().isEmpty() || cgpaValue == null) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.print("{\"status\":\"ERROR\",\"message\":\"Name, department, and CGPA are required.\"}");
            return;
        }

        final double cgpa;
        try {
            cgpa = Double.parseDouble(cgpaValue);
            if (!Double.isFinite(cgpa) || cgpa < 0 || cgpa > 10) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.print("{\"status\":\"ERROR\",\"message\":\"CGPA must be a number between 0 and 10.\"}");
            return;
        }

        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try {
                try (PreparedStatement account = con.prepareStatement(
                        "SELECT user_id FROM users WHERE user_email = ? AND role_id = 2")) {
                    account.setString(1, email.trim());
                    try (ResultSet rs = account.executeQuery()) {
                        if (!rs.next()) {
                            con.rollback();
                            resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
                            out.print("{\"status\":\"ERROR\",\"message\":\"Student account was not found in PostgreSQL.\"}");
                            return;
                        }
                    }
                }

                boolean exists;
                try (PreparedStatement find = con.prepareStatement(
                        "SELECT user_email FROM student_profiles WHERE user_email = ? FOR UPDATE")) {
                    find.setString(1, email.trim());
                    try (ResultSet rs = find.executeQuery()) {
                        exists = rs.next();
                    }
                }

                int rows;
                if (exists) {
                    try (PreparedStatement update = con.prepareStatement(
                            "UPDATE student_profiles SET name = ?, department = ?, cgpa = ?, " +
                                    "updated_at = CURRENT_TIMESTAMP WHERE user_email = ?")) {
                        update.setString(1, name.trim());
                        update.setString(2, department.trim());
                        update.setDouble(3, cgpa);
                        update.setString(4, email.trim());
                        rows = update.executeUpdate();
                    }
                } else {
                    try (PreparedStatement insert = con.prepareStatement(
                            "INSERT INTO student_profiles (user_email, name, department, cgpa) " +
                                    "VALUES (?, ?, ?, ?)")) {
                        insert.setString(1, email.trim());
                        insert.setString(2, name.trim());
                        insert.setString(3, department.trim());
                        insert.setDouble(4, cgpa);
                        rows = insert.executeUpdate();
                    }
                }

                if (rows < 1) {
                    con.rollback();
                    resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                    out.print("{\"status\":\"ERROR\",\"message\":\"PostgreSQL did not update the student profile.\"}");
                    return;
                }
                con.commit();
                out.print("{\"status\":\"SUCCESS\",\"message\":\"Student profile saved to PostgreSQL.\"}");
            } catch (Exception e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
        } catch (Exception e) {
            e.printStackTrace();
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            out.print("{\"status\":\"ERROR\",\"message\":\"Unable to save the student profile in PostgreSQL.\"}");
        }
    }

    private String escapeJson(String value) {
        if (value == null) return "";
        return value.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t");
    }
}