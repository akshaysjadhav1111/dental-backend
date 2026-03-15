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
@Document(collection = "visits")
public class Visit {

    @Id
    private String id;

    private String patientId;
    private String patientName;

    // Visit Details
    private LocalDateTime visitDate;
    private String symptoms;
    private String diagnosis;
    private String treatment;
    private String doctorNotes;

    // Prescription
    private List<Prescription> prescriptions;

    // Follow Up
    private LocalDateTime nextVisitDate;
    private String followUpNotes;

    // ── PAYMENT ───────────────────────────────────────────────────
    private Double treatmentCost;   // total charged for this visit
    private Double amountPaid;      // how much patient paid at this visit
    private String paymentStatus;   // "paid", "partial", "pending"
    // Balance for this visit = treatmentCost - amountPaid (computed, not stored)
}