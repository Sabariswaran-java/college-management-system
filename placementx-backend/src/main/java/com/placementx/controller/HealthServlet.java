package com.placementx.controller;

import com.placementx.config.DBConnection;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Connection;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/api/health")
public class HealthServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setHeader("Access-Control-Allow-Origin", "*");
        resp.setContentType("application/json");
        PrintWriter out = resp.getWriter();

        try (Connection con = DBConnection.getConnection()) {
            if (con != null) {
                out.print("{\"status\":\"ACTIVE\",\"database\":\"Connected to PostgreSQL\"}");
            } else {
                resp.setStatus(500);
                out.print("{\"status\":\"ERROR\",\"database\":\"Connection Failed\"}");
            }
        } catch (Exception e) {
            resp.setStatus(500);
            out.print("{\"error\":\"Database connection error\"}");
        }
    }
}