package com.sharnya.dental.model;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "patients")
public class Patient {

    @Id
    private String id;

    // Basic Information
    private String name;
    private Integer age;
    private String gender;
    private String contactNumber;
    private String email;
    private String address;

    // Medical Information
    private String bloodGroup;
    private String medicalHistory;
    private String allergies;
    private List<String> chronicConditions;

    // Dental Specific
    private String chiefComplaint;
    private String dentalHistory;

    // Timestamps
    private LocalDateTime registeredAt;
    private LocalDateTime lastVisit;
    private LocalDateTime nextFollowUp;

    // Status
    private String status; // "active", "inactive"

    private List<String> uploadedReports;

    // ── BILLING ─────────────────────────────────────────────────────
    // Running totals across ALL visits for this patient
    private Double totalBilled;    // sum of all visit treatmentCosts
    private Double totalPaid;      // sum of all payments made
    // Balance = totalBilled - totalPaid  (computed in controller, not stored)
}


