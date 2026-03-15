// package com.sharnya.dental.controller;

// import com.sharnya.dental.model.Visit;
// import com.sharnya.dental.repository.VisitRepository;
// import lombok.RequiredArgsConstructor;
// import org.springframework.http.ResponseEntity;
// import org.springframework.web.bind.annotation.*;

// import java.util.List;
// import java.util.Map;

// @RestController
// @RequestMapping("/api/payments")
// @CrossOrigin(origins = "http://localhost:3000")
// @RequiredArgsConstructor
// public class PaymentController {

//     private final VisitRepository visitRepository;

//     // ── Get payment summary for a patient ──────────────────────
//     @GetMapping("/summary/{patientId}")
//     public ResponseEntity<?> getPaymentSummary(@PathVariable String patientId) {
//         List<Visit> visits = visitRepository.findByPatientIdOrderByVisitDateDesc(patientId);

//         double totalBilled = visits.stream()
//             .filter(v -> v.getTreatmentCost() != null)
//             .mapToDouble(Visit::getTreatmentCost)
//             .sum();

//         double totalPaid = visits.stream()
//             .filter(v -> v.getAmountPaid() != null)
//             .mapToDouble(Visit::getAmountPaid)
//             .sum();

//         double totalDue = totalBilled - totalPaid;

//         long paidVisits    = visits.stream().filter(v -> "paid".equals(v.getPaymentStatus())).count();
//         long partialVisits = visits.stream().filter(v -> "partial".equals(v.getPaymentStatus())).count();
//         long pendingVisits = visits.stream().filter(v -> "pending".equals(v.getPaymentStatus())).count();

//         return ResponseEntity.ok(Map.of(
//             "totalBilled",    totalBilled,
//             "totalPaid",      totalPaid,
//             "totalDue",       totalDue,
//             "paidVisits",     paidVisits,
//             "partialVisits",  partialVisits,
//             "pendingVisits",  pendingVisits,
//             "totalVisits",    visits.size()
//         ));
//     }

//     // ── Record payment for a visit ──────────────────────────────
//     @PatchMapping("/record/{visitId}")
//     public ResponseEntity<?> recordPayment(
//             @PathVariable String visitId,
//             @RequestBody Map<String, Object> body) {

//         return visitRepository.findById(visitId).map(visit -> {
//             if (body.containsKey("amountPaid")) {
//                 double amountPaid = Double.parseDouble(body.get("amountPaid").toString());
//                 visit.setAmountPaid(amountPaid);

//                 // Auto-determine payment status
//                 double totalCost = visit.getTreatmentCost() != null ? visit.getTreatmentCost() : 0;
//                 if (amountPaid <= 0) {
//                     visit.setPaymentStatus("pending");
//                 } else if (amountPaid >= totalCost) {
//                     visit.setPaymentStatus("paid");
//                 } else {
//                     visit.setPaymentStatus("partial");
//                 }
//             }
//             if (body.containsKey("paymentMethod")) {
//                 visit.setPaymentMethod(body.get("paymentMethod").toString());
//             }
//             if (body.containsKey("paymentNotes")) {
//                 visit.setPaymentNotes(body.get("paymentNotes").toString());
//             }
//             return ResponseEntity.ok(visitRepository.save(visit));
//         }).orElse(ResponseEntity.notFound().build());
//     }
// }