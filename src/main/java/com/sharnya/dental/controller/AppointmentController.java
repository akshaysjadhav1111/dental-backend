package com.sharnya.dental.controller;

import com.sharnya.dental.model.Appointment;
import com.sharnya.dental.repository.AppointmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/appointments")
@CrossOrigin(origins = "http://localhost:3000")
@RequiredArgsConstructor
public class AppointmentController {

    private final AppointmentRepository appointmentRepository;

    // Get today's appointments
    @GetMapping("/today")
    public List<Appointment> getTodayAppointments() {
        return appointmentRepository
            .findByAppointmentDateOrderByAppointmentTimeAsc(LocalDate.now());
    }

    // Get appointments by date
    @GetMapping("/date/{date}")
    public List<Appointment> getByDate(@PathVariable String date) {
        return appointmentRepository
            .findByAppointmentDateOrderByAppointmentTimeAsc(LocalDate.parse(date));
    }

    // Get appointments for a patient
    @GetMapping("/patient/{patientId}")
    public List<Appointment> getByPatient(@PathVariable String patientId) {
        return appointmentRepository.findByPatientId(patientId);
    }

    // Add new appointment
    @PostMapping
    public ResponseEntity<Appointment> addAppointment(@RequestBody Appointment appointment) {
        if (appointment.getStatus() == null) {
            appointment.setStatus("scheduled");
        }
        Appointment saved = appointmentRepository.save(appointment);
        return ResponseEntity.ok(saved);
    }

    // Update appointment (e.g. mark as completed/cancelled)
    @PutMapping("/{id}")
    public ResponseEntity<Appointment> updateAppointment(
            @PathVariable String id,
            @RequestBody Appointment updated) {
        return appointmentRepository.findById(id).map(a -> {
            updated.setId(id);
            return ResponseEntity.ok(appointmentRepository.save(updated));
        }).orElse(ResponseEntity.notFound().build());
    }

    // Update status only
    @PatchMapping("/{id}/status")
    public ResponseEntity<Appointment> updateStatus(
            @PathVariable String id,
            @RequestBody Map<String, String> body) {
        return appointmentRepository.findById(id).map(a -> {
            a.setStatus(body.get("status"));
            return ResponseEntity.ok(appointmentRepository.save(a));
        }).orElse(ResponseEntity.notFound().build());
    }

    // Delete appointment
    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteAppointment(@PathVariable String id) {
        appointmentRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "Appointment deleted"));
    }

    // Count today's appointments (for dashboard)
    @GetMapping("/today/count")
    public ResponseEntity<?> getTodayCount() {
        long count = appointmentRepository
            .findByAppointmentDateOrderByAppointmentTimeAsc(LocalDate.now())
            .size();
        return ResponseEntity.ok(Map.of("count", count));
    }
}