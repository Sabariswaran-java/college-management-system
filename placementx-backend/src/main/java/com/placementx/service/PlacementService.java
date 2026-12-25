package com.placementx.service;

import com.placementx.model.Company;
import com.placementx.repository.CompanyDAO;
import java.util.List;

public class PlacementService {
    private CompanyDAO companyDAO = new CompanyDAO();

    public List<Company> fetchAllCompanies() {
        return companyDAO.getAllCompanies();
    }

    public boolean registerNewCompany(Company company) {
        if (company.getCtc() <= 0 || company.getMinCgpa() < 0) {
            return false; // Business Rule Validation
        }
        return companyDAO.addCompany(company);
    }

    public boolean removeCompany(int id) {
        return companyDAO.deleteCompany(id);
    }
}