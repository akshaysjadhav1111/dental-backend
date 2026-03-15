package com.sharnya.dental.model;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Prescription {
    private String medicineName;
    private String dosage;       // e.g. "500mg"
    private String frequency;    // e.g. "twice a day"
    private String duration;     // e.g. "5 days"
    private String instructions; // e.g. "after meals"
}
