package com.placementx.controller;

import com.placementx.config.DBConnection;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.PreparedStatement;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/api/register")
public class RegisterServlet extends HttpServlet {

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

        String role = req.getParameter("role");
        String username = req.getParameter("username");
        String name = req.getParameter("name");
        String password = req.getParameter("password");

        int roleId;
        if ("STUDENT".equalsIgnoreCase(role)) roleId = 1;
        else if ("TPO_ADMIN".equalsIgnoreCase(role)) roleId = 2;
        else if ("RECRUITER".equalsIgnoreCase(role)) roleId = 3;
        else if ("MANAGEMENT".equalsIgnoreCase(role)) roleId = 4;
        else {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.print("{\"status\":\"ERROR\",\"message\":\"A valid portal role is required.\"}");
            return;
        }

        if (username == null || username.trim().isEmpty() || name == null || name.trim().isEmpty()
                || password == null || password.isEmpty()) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            out.print("{\"status\":\"ERROR\",\"message\":\"User ID, name, and password are required.\"}");
            return;
        }

        try (Connection con = DBConnection.getConnection()) {
            String sql = "INSERT INTO users (user_name, user_email, user_password, role_id) VALUES (?, ?, ?, ?)";
            try (PreparedStatement stmt = con.prepareStatement(sql)) {
                stmt.setString(1, name.trim());
                stmt.setString(2, username.trim());
                stmt.setString(3, password);
                stmt.setInt(4, roleId);
                int rows = stmt.executeUpdate();
                if (rows == 1) {
                    out.print("{\"status\":\"SUCCESS\",\"message\":\"Account created in PostgreSQL.\"}");
                } else {
                    resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
                    out.print("{\"status\":\"ERROR\",\"message\":\"PostgreSQL did not create the account.\"}");
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            resp.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            out.print("{\"status\":\"ERROR\",\"message\":\"Unable to create the account in PostgreSQL. Verify the user ID is unique.\"}");
        }
    }

    private void setCorsHeaders(HttpServletResponse resp) {
        resp.setHeader("Access-Control-Allow-Origin", "*");
        resp.setHeader("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        resp.setHeader("Access-Control-Allow-Headers", "Content-Type, Authorization");
    }
}