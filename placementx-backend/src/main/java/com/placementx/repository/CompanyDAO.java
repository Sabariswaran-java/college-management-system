package com.placementx.repository;

import com.placementx.config.DBConnection;
import com.placementx.model.Company;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CompanyDAO {

    public List<Company> getAllCompanies() {
        List<Company> list = new ArrayList<>();
        String sql = "SELECT * FROM companies ORDER BY id DESC";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            while (rs.next()) {
                list.add(new Company(
                    rs.getInt("id"),
                    rs.getString("name"),
                    rs.getString("sector"),
                    rs.getDouble("ctc"),
                    rs.getString("location"),
                    rs.getDouble("min_cgpa"),
                    rs.getString("role")
                ));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }

    public boolean addCompany(Company company) {
        String sql = "INSERT INTO companies (name, sector, ctc, location, min_cgpa, role) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setString(1, company.getName());
            stmt.setString(2, company.getSector());
            stmt.setDouble(3, company.getCtc());
            stmt.setString(4, company.getLocation());
            stmt.setDouble(5, company.getMinCgpa());
            stmt.setString(6, company.getRole());
            return stmt.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean deleteCompany(int id) {
        String sql = "DELETE FROM companies WHERE id = ?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement stmt = con.prepareStatement(sql)) {
            stmt.setInt(1, id);
            return stmt.executeUpdate() > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
}