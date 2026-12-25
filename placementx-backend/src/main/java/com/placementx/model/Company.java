package com.placementx.model;

public class Company {
    private int id;
    private String name;
    private String sector;
    private double ctc;
    private String location;
    private double minCgpa;
    private String role;

    public Company() {}

    public Company(int id, String name, String sector, double ctc, String location, double minCgpa, String role) {
        this.id = id;
        this.name = name;
        this.sector = sector;
        this.ctc = ctc;
        this.location = location;
        this.minCgpa = minCgpa;
        this.role = role;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getSector() { return sector; }
    public void setSector(String sector) { this.sector = sector; }

    public double getCtc() { return ctc; }
    public void setCtc(double ctc) { this.ctc = ctc; }

    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }

    public double getMinCgpa() { return minCgpa; }
    public void setMinCgpa(double minCgpa) { this.minCgpa = minCgpa; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
}