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

@WebServlet("/api/jobs")
public class JobServlet extends HttpServlet {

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
            String sql = "SELECT job_id, recruiter_id, company, title, salary, vacancy, posted_date " +
                    "FROM jobs ORDER BY posted_date DESC, job_id";
            try (PreparedStatement stmt = con.prepareStatement(sql);
                 ResultSet rs = stmt.executeQuery()) {
                StringBuilder json = new StringBuilder("[");
                boolean first = true;
                while (rs.next()) {
                    if (!first) json.append(",");
                    first = false;
                    json.append("{\"id\":").append(rs.getInt("job_id"))
                            .append(",\"recruiter_id\":\"").append(escapeJson(rs.getString("recruiter_id")))
                            .append("\",\"company\":\"").append(escapeJson(rs.getString("company")))
                            .append("\",\"title\":\"").append(escapeJson(rs.getString("title")))
                            .append("\",\"salary\":\"").append(escapeJson(rs.getString("salary")))
                            .append("\",\"vacancy\":").append(rs.getInt("vacancy"))
                            .append(",\"posted_date\":\"").append(escapeJson(rs.getString("posted_date"))).append("\"}");
                }
                json.append("]");
                out.print(json.toString());
            }
        } catch (Exception e) {
            e.printStackTrace();
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            out.print("{\"status\":\"ERROR\",\"message\":\"Unable to load jobs from PostgreSQL\"}");
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        setCorsHeaders(resp);
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        String jobId = req.getParameter("id");
        if (jobId == null || jobId.trim().isEmpty()) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().print("{\"status\":\"ERROR\",\"message\":\"A job ID is required.\"}");
            return;
        }

        try (Connection con = DBConnection.getConnection()) {
            con.setAutoCommit(false);
            try (PreparedStatement applications = con.prepareStatement("DELETE FROM applications WHERE job_id = ?");
                 PreparedStatement job = con.prepareStatement("DELETE FROM jobs WHERE job_id = ?")) {
                int id = Integer.parseInt(jobId);
                applications.setInt(1, id);
                applications.executeUpdate();
                job.setInt(1, id);
                int deleted = job.executeUpdate();
                if (deleted != 1) {
                    con.rollback();
                    resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
                    resp.getWriter().print("{\"status\":\"ERROR\",\"message\":\"Job not found in PostgreSQL.\"}");
                    return;
                }
                con.commit();
                resp.getWriter().print("{\"status\":\"SUCCESS\",\"message\":\"Job and associated applications deleted from PostgreSQL.\"}");
            } catch (Exception e) {
                con.rollback();
                throw e;
            } finally {
                con.setAutoCommit(true);
            }
        } catch (Exception e) {
            e.printStackTrace();
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            resp.getWriter().print("{\"status\":\"ERROR\",\"message\":\"Unable to delete the job in PostgreSQL.\"}");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        setCorsHeaders(resp);
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        PrintWriter out = resp.getWriter();

        String action = req.getParameter("action");
        String recruiterId = req.getParameter("recruiterId");
        String company = req.getParameter("company");
        String title = req.getParameter("title");
        String salary = req.getParameter("salary");
        String vacancyStr = req.getParameter("vacancy");
        String jobIdStr = req.getParameter("jobId");

        if ("DELETE".equalsIgnoreCase(action)) {
            doDelete(req, resp);
            return;
        }

        if (recruiterId == null || recruiterId.trim().isEmpty() || company == null || company.trim().isEmpty()
                || title == null || title.trim().isEmpty() || salary == null || salary.trim().isEmpty()
                || vacancyStr == null || vacancyStr.trim().isEmpty()) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.print("{\"status\":\"ERROR\",\"message\":\"Recruiter, company, title, package, and vacancy are required.\"}");
            return;
        }

        final int vacancy;
        try {
            vacancy = Integer.parseInt(vacancyStr.trim());
            if (vacancy < 1) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.print("{\"status\":\"ERROR\",\"message\":\"Vacancy must be a positive whole number.\"}");
            return;
        }

        try (Connection con = DBConnection.getConnection()) {
            if ("UPDATE".equalsIgnoreCase(action)) {
                String sql = "UPDATE jobs SET company = ?, title = ?, salary = ?, vacancy = ? WHERE job_id = ? AND recruiter_id = ?";
                try (PreparedStatement stmt = con.prepareStatement(sql)) {
                    stmt.setString(1, company.trim());
                    stmt.setString(2, title.trim());
                    stmt.setString(3, salary.trim());
                    stmt.setInt(4, vacancy);
                    stmt.setInt(5, Integer.parseInt(jobIdStr));
                    stmt.setString(6, recruiterId.trim());
                    if (stmt.executeUpdate() != 1) {
                        resp.setStatus(HttpServletResponse.SC_NOT_FOUND);
                        out.print("{\"status\":\"ERROR\",\"message\":\"Job not found for this recruiter.\"}");
                        return;
                    }
                }
                out.print("{\"status\":\"SUCCESS\",\"message\":\"Job updated in PostgreSQL.\"}");
            } else {
                String sql = "INSERT INTO jobs (recruiter_id, company, title, salary, vacancy, posted_date) VALUES (?, ?, ?, ?, ?, CURRENT_DATE)";
                try (PreparedStatement stmt = con.prepareStatement(sql)) {
                    stmt.setString(1, recruiterId.trim());
                    stmt.setString(2, company.trim());
                    stmt.setString(3, title.trim());
                    stmt.setString(4, salary.trim());
                    stmt.setInt(5, vacancy);
                    if (stmt.executeUpdate() != 1) {
                        resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                        out.print("{\"status\":\"ERROR\",\"message\":\"PostgreSQL did not create the job.\"}");
                        return;
                    }
                }
                out.print("{\"status\":\"SUCCESS\",\"message\":\"Job saved to PostgreSQL.\"}");
            }
        } catch (Exception e) {
            e.printStackTrace();
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            out.print("{\"status\":\"ERROR\",\"message\":\"Unable to save the job in PostgreSQL. Verify the vacancy is a valid number.\"}");
        }
    }

    private String escapeJson(String value) {
        if (value == null) return "";
        return value.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t");
    }
}