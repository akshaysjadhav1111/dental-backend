package com.sharnya.dental.controller;

import com.sharnya.dental.model.Patient;
import com.sharnya.dental.model.Visit;
import com.sharnya.dental.repository.PatientRepository;
import com.sharnya.dental.repository.VisitRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

@RestController
@RequestMapping("/api/patients")
@CrossOrigin(origins = "http://localhost:3000")
@RequiredArgsConstructor
public class PatientController {

    private final PatientRepository patientRepository;
    private final VisitRepository visitRepository;

    @GetMapping
    public List<Patient> getAllPatients() {
        return patientRepository.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Patient> getPatient(@PathVariable String id) {
        return patientRepository.findById(id)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<Patient> addPatient(@RequestBody Patient patient) {
        patient.setRegisteredAt(LocalDateTime.now());
        patient.setStatus("active");
        if (patient.getTotalBilled() == null) patient.setTotalBilled(0.0);
        if (patient.getTotalPaid()   == null) patient.setTotalPaid(0.0);
        Patient saved = patientRepository.save(patient);
        return ResponseEntity.ok(saved);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Patient> updatePatient(@PathVariable String id,
                                                  @RequestBody Patient updated) {
        return patientRepository.findById(id).map(p -> {
            updated.setId(id);
            updated.setRegisteredAt(p.getRegisteredAt());
            // Preserve billing totals when doing a basic edit (EditPatient page doesn't touch these)
            if (updated.getTotalBilled() == null) updated.setTotalBilled(p.getTotalBilled() != null ? p.getTotalBilled() : 0.0);
            if (updated.getTotalPaid()   == null) updated.setTotalPaid(p.getTotalPaid()     != null ? p.getTotalPaid()   : 0.0);
            return ResponseEntity.ok(patientRepository.save(updated));
        }).orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/search")
    public List<Patient> searchPatients(@RequestParam String q) {
        return patientRepository.findByNameContainingIgnoreCase(q);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deletePatient(@PathVariable String id) {
        patientRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "Patient deleted"));
    }

    @GetMapping("/stats")
    public ResponseEntity<?> getStats() {
        long total  = patientRepository.count();
        long active = patientRepository.findByStatus("active").size();

        LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
        LocalDateTime endOfDay   = startOfDay.plusDays(1);
        long todayVisits = patientRepository.findAll().stream()
            .filter(p -> p.getRegisteredAt() != null
                && p.getRegisteredAt().isAfter(startOfDay)
                && p.getRegisteredAt().isBefore(endOfDay))
            .count();

        LocalDateTime startOfToday = LocalDate.now().atStartOfDay();
        LocalDateTime endOfToday   = startOfToday.plusDays(1);
        long followups = visitRepository.findAll().stream()
            .filter(v -> v.getNextVisitDate() != null
                && !v.getNextVisitDate().isBefore(startOfToday)
                && v.getNextVisitDate().isBefore(endOfToday))
            .count();

        return ResponseEntity.ok(Map.of(
            "total",          total,
            "today",          todayVisits,
            "followups",      followups,
            "activePatients", active
        ));
    }

    // ── BILLING ENDPOINTS ────────────────────────────────────────────

    /**
     * GET /api/patients/{id}/billing
     * Returns full billing summary: totalBilled, totalPaid, balance,
     * plus a breakdown per visit.
     */
    @GetMapping("/{id}/billing")
    public ResponseEntity<?> getBillingSummary(@PathVariable String id) {
        return patientRepository.findById(id).map(patient -> {
            List<Visit> visits = visitRepository.findByPatientIdOrderByVisitDateDesc(id);

            double totalBilled = 0.0;
            double totalPaid   = 0.0;

            for (Visit v : visits) {
                if (v.getTreatmentCost() != null) totalBilled += v.getTreatmentCost();
                if (v.getAmountPaid()    != null) totalPaid   += v.getAmountPaid();
            }

            // Also sync these on the patient document
            patient.setTotalBilled(totalBilled);
            patient.setTotalPaid(totalPaid);
            patientRepository.save(patient);

            Map<String, Object> result = new HashMap<>();
            result.put("totalBilled", totalBilled);
            result.put("totalPaid",   totalPaid);
            result.put("balance",     totalBilled - totalPaid);
            result.put("visits",      visits.stream().map(v -> {
                Map<String, Object> vm = new HashMap<>();
                vm.put("id",            v.getId());
                vm.put("visitDate",     v.getVisitDate());
                vm.put("diagnosis",     v.getDiagnosis());
                vm.put("treatment",     v.getTreatment());
                vm.put("treatmentCost", v.getTreatmentCost() != null ? v.getTreatmentCost() : 0.0);
                vm.put("amountPaid",    v.getAmountPaid()    != null ? v.getAmountPaid()    : 0.0);
                vm.put("balance",       (v.getTreatmentCost() != null ? v.getTreatmentCost() : 0.0)
                                      - (v.getAmountPaid()    != null ? v.getAmountPaid()    : 0.0));
                vm.put("paymentStatus", v.getPaymentStatus() != null ? v.getPaymentStatus() : "pending");
                return vm;
            }).toList());

            return ResponseEntity.ok(result);
        }).orElse(ResponseEntity.notFound().build());
    }

    /**
     * POST /api/patients/{id}/billing/payment
     * Add a standalone payment (not tied to a specific visit).
     * Body: { amount: 500.0, note: "partial payment" }
     * This distributes the payment across oldest pending visits first,
     * and updates the patient's totalPaid.
     */
    @PostMapping("/{id}/billing/payment")
    public ResponseEntity<?> addPayment(@PathVariable String id,
                                         @RequestBody Map<String, Object> body) {
        return patientRepository.findById(id).map(patient -> {
            double amount = Double.parseDouble(body.get("amount").toString());

            // Get all visits with pending balance, oldest first
            List<Visit> visits = visitRepository.findByPatientIdOrderByVisitDateDesc(id);
            // Reverse to apply to oldest first
            java.util.Collections.reverse(visits);

            double remaining = amount;
            for (Visit v : visits) {
                if (remaining <= 0) break;
                double cost    = v.getTreatmentCost() != null ? v.getTreatmentCost() : 0.0;
                double paid    = v.getAmountPaid()    != null ? v.getAmountPaid()    : 0.0;
                double balance = cost - paid;
                if (balance <= 0) continue;

                double apply = Math.min(remaining, balance);
                v.setAmountPaid(paid + apply);
                remaining -= apply;

                // Update paymentStatus
                double newBalance = cost - v.getAmountPaid();
                if (newBalance <= 0.001) {
                    v.setPaymentStatus("paid");
                } else {
                    v.setPaymentStatus("partial");
                }
                visitRepository.save(v);
            }

            // Recalculate patient totals
            List<Visit> allVisits = visitRepository.findByPatientIdOrderByVisitDateDesc(id);
            double totalBilled = allVisits.stream().mapToDouble(v -> v.getTreatmentCost() != null ? v.getTreatmentCost() : 0.0).sum();
            double totalPaid   = allVisits.stream().mapToDouble(v -> v.getAmountPaid()    != null ? v.getAmountPaid()    : 0.0).sum();
            patient.setTotalBilled(totalBilled);
            patient.setTotalPaid(totalPaid);
            patientRepository.save(patient);

            Map<String, Object> result = new HashMap<>();
            result.put("message",     "Payment recorded successfully");
            result.put("totalBilled", totalBilled);
            result.put("totalPaid",   totalPaid);
            result.put("balance",     totalBilled - totalPaid);
            return ResponseEntity.ok(result);

        }).orElse(ResponseEntity.notFound().build());
    }
}