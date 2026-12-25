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

@WebServlet("/api/companies")
public class CompanyServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        setupCorsHeaders(resp);
        resp.setContentType("application/json");
        PrintWriter out = resp.getWriter();
        StringBuilder json = new StringBuilder("[");

        try (Connection con = DBConnection.getConnection()) {
            PreparedStatement stmt = con.prepareStatement("SELECT * FROM companies ORDER BY id DESC");
            ResultSet rs = stmt.executeQuery();
            boolean first = true;
            while (rs.next()) {
                if (!first) json.append(",");
                json.append(String.format("{\"id\":%d,\"name\":\"%s\",\"sector\":\"%s\",\"ctc\":\"%s\",\"location\":\"%s\",\"minCgpa\":\"%s\",\"role\":\"%s\"}",
                        rs.getInt("id"), rs.getString("name"), rs.getString("sector"),
                        rs.getString("ctc"), rs.getString("location"), rs.getString("min_cgpa"), rs.getString("role")));
                first = false;
            }
            json.append("]");
            out.print(json.toString());
        } catch (Exception e) {
            resp.setStatus(500);
            out.print("{\"error\":\"Failed to fetch companies\"}");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        setupCorsHeaders(resp);
        String idStr = req.getParameter("id");
        String name = req.getParameter("name");
        String sector = req.getParameter("sector");
        String ctc = req.getParameter("ctc");
        String location = req.getParameter("location");
        String minCgpa = req.getParameter("minCgpa");
        String role = req.getParameter("role");

        try (Connection con = DBConnection.getConnection()) {
            PreparedStatement stmt;
            if (idStr != null && !idStr.trim().isEmpty()) {
                // UPDATE existing record
                String sql = "UPDATE companies SET name=?, sector=?, ctc=?, location=?, min_cgpa=?, role=? WHERE id=?";
                stmt = con.prepareStatement(sql);
                stmt.setString(1, name);
                stmt.setString(2, sector);
                stmt.setString(3, ctc);
                stmt.setString(4, location);
                stmt.setString(5, minCgpa);
                stmt.setString(6, role);
                stmt.setInt(7, Integer.parseInt(idStr));
            } else {
                // INSERT new record
                String sql = "INSERT INTO companies (name, sector, ctc, location, min_cgpa, role) VALUES (?, ?, ?, ?, ?, ?)";
                stmt = con.prepareStatement(sql);
                stmt.setString(1, name);
                stmt.setString(2, sector);
                stmt.setString(3, ctc);
                stmt.setString(4, location);
                stmt.setString(5, minCgpa);
                stmt.setString(6, role);
            }
            stmt.executeUpdate();
            resp.getWriter().print("{\"message\":\"Success\"}");
        } catch (Exception e) {
            resp.setStatus(500);
            resp.getWriter().print("{\"error\":\"Database operation failed\"}");
        }
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        setupCorsHeaders(resp);
        int id = Integer.parseInt(req.getParameter("id"));

        try (Connection con = DBConnection.getConnection()) {
            PreparedStatement stmt = con.prepareStatement("DELETE FROM companies WHERE id = ?");
            stmt.setInt(1, id);
            stmt.executeUpdate();
            resp.getWriter().print("{\"message\":\"Deleted successfully\"}");
        } catch (Exception e) {
            resp.setStatus(500);
            resp.getWriter().print("{\"error\":\"Failed to delete\"}");
        }
    }

    @Override
    protected void doOptions(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        setupCorsHeaders(resp);
        resp.setStatus(HttpServletResponse.SC_OK);
    }

    private void setupCorsHeaders(HttpServletResponse resp) {
        resp.setHeader("Access-Control-Allow-Origin", "*");
        resp.setHeader("Access-Control-Allow-Methods", "GET, POST, DELETE, OPTIONS");
        resp.setHeader("Access-Control-Allow-Headers", "Content-Type");
    }
}