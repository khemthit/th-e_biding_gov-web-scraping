package com.example.web_scrapergov_egp;

public class DataRecord {
    private String uid;
    private String department;
    private String title;
    private String announcementDate;
    private String announcementExpire;
    private double budget;
    private String status;

    public DataRecord(String uid, String department, String title, String announcementDate, String announcementExpire,
            double budget, String status) {
        this.uid = uid;
        this.department = department;
        this.title = title;
        this.announcementDate = announcementDate;
        this.announcementExpire = announcementExpire;
        this.budget = budget;
        this.status = status;
    }

    // Getter methods
    public String getUid() {
        return uid;
    }

    public String getDepartment() {
        return department;
    }

    public String getTitle() {
        return title;
    }

    public String getAnnouncementDate() {
        return announcementDate;
    }

    public String getAnnouncementExpire() {
        return announcementExpire;
    }

    public double getBudget() {
        return budget;
    }

    public String getStatus() {
        return status;
    }

    @Override
    public String toString() {
        return "DataRecord{" +
                "uid='" + uid + '\'' +
                ", department='" + department + '\'' +
                ", title='" + title + '\'' +
                ", announcementDate='" + announcementDate + '\'' +
                ", announcementExpire='" + announcementExpire + '\'' +
                ", budget=" + budget +
                ", status='" + status + '\'' +
                '}';
    }
}
