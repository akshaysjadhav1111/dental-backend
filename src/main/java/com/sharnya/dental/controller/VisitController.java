package com.sharnya.dental.controller;

import com.sharnya.dental.model.Visit;
import com.sharnya.dental.repository.VisitRepository;
import com.sharnya.dental.repository.PatientRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/visits")
@CrossOrigin(origins = "http://localhost:3000")
@RequiredArgsConstructor
public class VisitController {

    private final VisitRepository visitRepository;
    private final PatientRepository patientRepository;

    @GetMapping("/patient/{patientId}")
    public List<Visit> getVisitsByPatient(@PathVariable String patientId) {
        return visitRepository.findByPatientIdOrderByVisitDateDesc(patientId);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Visit> getVisit(@PathVariable String id) {
        return visitRepository.findById(id)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<Visit> addVisit(@RequestBody Visit visit) {
        visit.setVisitDate(LocalDateTime.now());

        // Auto-set paymentStatus based on amounts
        visit.setPaymentStatus(resolvePaymentStatus(visit));

        patientRepository.findById(visit.getPatientId()).ifPresent(patient -> {
            patient.setLastVisit(LocalDateTime.now());
            if (visit.getNextVisitDate() != null) {
                patient.setNextFollowUp(visit.getNextVisitDate());
            }
            patientRepository.save(patient);
        });

        Visit saved = visitRepository.save(visit);

        // Sync patient billing totals
        syncPatientBilling(visit.getPatientId());

        return ResponseEntity.ok(saved);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Visit> updateVisit(@PathVariable String id, @RequestBody Visit updated) {
        return visitRepository.findById(id).map(v -> {
            updated.setId(id);
            updated.setVisitDate(v.getVisitDate());
            updated.setPaymentStatus(resolvePaymentStatus(updated));
            Visit saved = visitRepository.save(updated);
            syncPatientBilling(updated.getPatientId());
            return ResponseEntity.ok(saved);
        }).orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteVisit(@PathVariable String id) {
        visitRepository.findById(id).ifPresent(v -> {
            visitRepository.deleteById(id);
            syncPatientBilling(v.getPatientId());
        });
        return ResponseEntity.ok(Map.of("message", "Visit deleted"));
    }

    @GetMapping("/followups")
    public List<Visit> getFollowUps() {
        return visitRepository.findByNextVisitDateIsNotNull();
    }

    // ── Helpers ──────────────────────────────────────────────────────

    private String resolvePaymentStatus(Visit visit) {
        double cost = visit.getTreatmentCost() != null ? visit.getTreatmentCost() : 0.0;
        double paid = visit.getAmountPaid()    != null ? visit.getAmountPaid()    : 0.0;
        if (cost <= 0)            return visit.getPaymentStatus() != null ? visit.getPaymentStatus() : "pending";
        if (paid >= cost - 0.001) return "paid";
        if (paid > 0)             return "partial";
        return "pending";
    }

    /** Recalculates and saves totalBilled / totalPaid on the Patient document. */
    private void syncPatientBilling(String patientId) {
        if (patientId == null) return;
        patientRepository.findById(patientId).ifPresent(patient -> {
            List<Visit> visits = visitRepository.findByPatientIdOrderByVisitDateDesc(patientId);
            double totalBilled = visits.stream().mapToDouble(v -> v.getTreatmentCost() != null ? v.getTreatmentCost() : 0.0).sum();
            double totalPaid   = visits.stream().mapToDouble(v -> v.getAmountPaid()    != null ? v.getAmountPaid()    : 0.0).sum();
            patient.setTotalBilled(totalBilled);
            patient.setTotalPaid(totalPaid);
            patientRepository.save(patient);
        });
    }
}