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

@WebServlet("/api/applications")
public class ApplicationServlet extends HttpServlet {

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
            String sql = "SELECT * FROM applications ORDER BY app_id DESC";
            try (PreparedStatement stmt = con.prepareStatement(sql);
                 ResultSet rs = stmt.executeQuery()) {
                StringBuilder json = new StringBuilder("[");
                boolean first = true;
                while (rs.next()) {
                    if (!first) json.append(",");
                    first = false;
                    json.append("{\"id\":").append(rs.getInt("app_id"))
                            .append(",\"job_id\":").append(rs.getInt("job_id"))
                            .append(",\"student_id\":\"").append(escapeJson(rs.getString("student_id")))
                            .append("\",\"student_name\":\"").append(escapeJson(rs.getString("student_name")))
                            .append("\",\"roll_number\":\"").append(escapeJson(rs.getString("roll_number")))
                            .append("\",\"dept\":\"").append(escapeJson(rs.getString("dept")))
                            .append("\",\"cgpa\":\"").append(escapeJson(rs.getString("cgpa")))
                            .append("\",\"company\":\"").append(escapeJson(rs.getString("company")))
                            .append("\",\"role\":\"").append(escapeJson(rs.getString("role")))
                            .append("\",\"recruiter_id\":\"").append(escapeJson(rs.getString("recruiter_id")))
                            .append("\",\"status\":\"").append(escapeJson(rs.getString("status")))
                            .append("\",\"applied_date\":\"").append(escapeJson(optionalColumn(rs, "applied_date")))
                            .append("\",\"status_updated_at\":\"").append(escapeJson(optionalColumn(rs, "status_updated_at"))).append("\"}");
                }
                json.append("]");
                out.print(json.toString());
            }
        } catch (Exception e) {
            e.printStackTrace();
            resp.setStatus(500);
            out.print("{\"status\":\"ERROR\",\"message\":\"Unable to load applications from PostgreSQL\"}");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        setCorsHeaders(resp);
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        PrintWriter out = resp.getWriter();

        String action = req.getParameter("action");

        try (Connection con = DBConnection.getConnection()) {
            if ("UPDATE_STATUS".equalsIgnoreCase(action)) {
                String appIdStr = req.getParameter("appId");
                String status = req.getParameter("status");
                if (!"PENDING".equalsIgnoreCase(status) && !"SELECTED".equalsIgnoreCase(status)
                        && !"REJECTED".equalsIgnoreCase(status)) {
                    resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    out.print("{\"status\":\"ERROR\",\"message\":\"Application status must be PENDING, SELECTED, or REJECTED.\"}");
                    return;
                }
                String sql = "UPDATE applications SET status = ?, status_updated_at = CURRENT_TIMESTAMP WHERE app_id = ?";
                try (PreparedStatement stmt = con.prepareStatement(sql)) {
                    stmt.setString(1, status.toUpperCase());
                    stmt.setInt(2, Integer.parseInt(appIdStr));
                    if (stmt.executeUpdate() != 1) {
                        resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
                        out.print("{\"status\":\"ERROR\",\"message\":\"Application not found in PostgreSQL.\"}");
                        return;
                    }
                }
                out.print("{\"status\":\"SUCCESS\",\"message\":\"Candidate status and activity timestamp updated in PostgreSQL.\"}");
            } else {
                int jobId = Integer.parseInt(req.getParameter("jobId"));
                String studentId = req.getParameter("studentId");
                String studentName = req.getParameter("studentName");
                String rollNumber = req.getParameter("rollNumber");
                String dept = req.getParameter("dept");
                String cgpa = req.getParameter("cgpa");
                String company = req.getParameter("company");
                String role = req.getParameter("role");
                String recruiterId = req.getParameter("recruiterId");

                if (studentId == null || studentId.trim().isEmpty() || studentName == null
                        || company == null || role == null || recruiterId == null) {
                    resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    out.print("{\"status\":\"ERROR\",\"message\":\"A job, student, company, role, and recruiter are required.\"}");
                    return;
                }

                try (PreparedStatement existing = con.prepareStatement(
                        "SELECT app_id FROM applications WHERE job_id = ? AND student_id = ?")) {
                    existing.setInt(1, jobId);
                    existing.setString(2, studentId);
                    try (ResultSet rs = existing.executeQuery()) {
                        if (rs.next()) {
                            resp.setStatus(HttpServletResponse.SC_CONFLICT);
                            out.print("{\"status\":\"ERROR\",\"message\":\"You have already applied to this campus drive.\"}");
                            return;
                        }
                    }
                }

                String sql = "INSERT INTO applications (job_id, student_id, student_name, roll_number, dept, cgpa, company, role, recruiter_id, status) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'PENDING')";
                try (PreparedStatement stmt = con.prepareStatement(sql)) {
                    stmt.setInt(1, jobId);
                    stmt.setString(2, studentId);
                    stmt.setString(3, studentName);
                    stmt.setString(4, rollNumber);
                    stmt.setString(5, dept);
                    stmt.setString(6, cgpa);
                    stmt.setString(7, company);
                    stmt.setString(8, role);
                    stmt.setString(9, recruiterId);
                    if (stmt.executeUpdate() != 1) {
                        resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                        out.print("{\"status\":\"ERROR\",\"message\":\"PostgreSQL did not save the application.\"}");
                        return;
                    }
                }
                out.print("{\"status\":\"SUCCESS\",\"message\":\"Application saved to PostgreSQL.\"}");
            }
        } catch (Exception e) {
            e.printStackTrace();
            resp.setStatus(500);
            String message = e instanceof java.sql.SQLException
                    && "42703".equals(((java.sql.SQLException) e).getSQLState())
                    ? "Apply database/migrations/001_application_status_timestamp.sql before updating application status."
                    : "Unable to save the application in PostgreSQL.";
            out.print("{\"status\":\"ERROR\", \"message\":\"" + message + "\"}");
        }
    }

    private String optionalColumn(ResultSet rs, String column) throws java.sql.SQLException {
        java.sql.ResultSetMetaData metadata = rs.getMetaData();
        for (int index = 1; index <= metadata.getColumnCount(); index++) {
            if (column.equalsIgnoreCase(metadata.getColumnLabel(index))) return rs.getString(index);
        }
        return "";
    }

    private String escapeJson(String value) {
        if (value == null) return "";
        return value.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t");
    }
}