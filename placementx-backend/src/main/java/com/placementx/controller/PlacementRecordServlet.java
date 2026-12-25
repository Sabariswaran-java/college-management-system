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

@WebServlet("/api/records")
public class PlacementRecordServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setHeader("Access-Control-Allow-Origin", "*");
        resp.setContentType("application/json");
        PrintWriter out = resp.getWriter();
        StringBuilder json = new StringBuilder("[");

        try (Connection con = DBConnection.getConnection()) {
            PreparedStatement stmt = con.prepareStatement("SELECT * FROM placement_records ORDER BY id DESC");
            ResultSet rs = stmt.executeQuery();
            boolean first = true;
            while (rs.next()) {
                if (!first) json.append(",");
                json.append(String.format("{\"id\":%d,\"studentName\":\"%s\",\"companyName\":\"%s\",\"packageOffered\":%.2f,\"offerDate\":\"%s\"}",
                        rs.getInt("id"), rs.getString("student_name"), rs.getString("company_name"),
                        rs.getDouble("package_offered"), rs.getString("offer_date")));
                first = false;
            }
            json.append("]");
            out.print(json.toString());
        } catch (Exception e) {
            resp.setStatus(500);
            out.print("{\"error\":\"Failed to fetch records\"}");
        }
    }
}