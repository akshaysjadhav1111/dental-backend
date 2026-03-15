package com.sharnya.dental.model;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "appointments")
public class Appointment {

    @Id
    private String id;

    private String patientId;
    private String patientName;
    private String patientContact;
    private String patientAge;

    private LocalDate appointmentDate;  // e.g. 2026-03-05
    private String appointmentTime;     // e.g. "10:30 AM" — doctor types manually

    private String reason;              // reason for visit
    private String status;              // "scheduled", "completed", "cancelled"
    private String notes;               // any extra notes
}