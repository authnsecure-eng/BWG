package com.pcmc.bwg.dto.report;

import com.pcmc.bwg.entity.enums.SurveyStatus;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public class AdminReportResponse {

    private Long id;
    private String applicationNo;
    private String bwgName;
    private String contactPerson;
    private String mobileNo;
    private String zone;
    private String ward;
    private String category;
    private SurveyStatus status;
    private OffsetDateTime submittedAt;
    private String officerName;
    private String agencyName;
    private BigDecimal totalWasteKgDay;
    private String wasteSegregatedAtSource;
    private String dryWasteChannelizedTo;
    private String cpcbAckNumber;
    private String mobileSurveyId;
    // Officer-side waste-visit progress ("pending"/"approved"), read from the
    // mobile backend's own "surveys" table and set after construction - see
    // AdminReportService. Null for surveys entered directly in the admin panel.
    private String visitStatus;

    public AdminReportResponse(Long id, String applicationNo, String bwgName, String contactPerson,
                                String mobileNo, String zone, String ward, String category,
                                SurveyStatus status, OffsetDateTime submittedAt,
                                String officerName, String agencyName, BigDecimal totalWasteKgDay,
                                String wasteSegregatedAtSource, String dryWasteChannelizedTo,
                                String cpcbAckNumber, String mobileSurveyId) {
        this.id = id;
        this.applicationNo = applicationNo;
        this.bwgName = bwgName;
        this.contactPerson = contactPerson;
        this.mobileNo = mobileNo;
        this.zone = zone;
        this.ward = ward;
        this.category = category;
        this.status = status;
        this.submittedAt = submittedAt;
        this.officerName = officerName;
        this.agencyName = agencyName;
        this.totalWasteKgDay = totalWasteKgDay;
        this.wasteSegregatedAtSource = wasteSegregatedAtSource;
        this.dryWasteChannelizedTo = dryWasteChannelizedTo;
        this.cpcbAckNumber = cpcbAckNumber;
        this.mobileSurveyId = mobileSurveyId;
    }

    public Long getId() {
        return id;
    }

    public String getApplicationNo() {
        return applicationNo;
    }

    public String getBwgName() {
        return bwgName;
    }

    public String getContactPerson() {
        return contactPerson;
    }

    public String getMobileNo() {
        return mobileNo;
    }

    public String getZone() {
        return zone;
    }

    public String getWard() {
        return ward;
    }

    public String getCategory() {
        return category;
    }

    public SurveyStatus getStatus() {
        return status;
    }

    public OffsetDateTime getSubmittedAt() {
        return submittedAt;
    }

    public String getOfficerName() {
        return officerName;
    }

    public String getAgencyName() {
        return agencyName;
    }

    public BigDecimal getTotalWasteKgDay() {
        return totalWasteKgDay;
    }

    public String getWasteSegregatedAtSource() {
        return wasteSegregatedAtSource;
    }

    public String getDryWasteChannelizedTo() {
        return dryWasteChannelizedTo;
    }

    public String getCpcbAckNumber() {
        return cpcbAckNumber;
    }

    public String getMobileSurveyId() {
        return mobileSurveyId;
    }

    public String getVisitStatus() {
        return visitStatus;
    }

    public void setVisitStatus(String visitStatus) {
        this.visitStatus = visitStatus;
    }
}
