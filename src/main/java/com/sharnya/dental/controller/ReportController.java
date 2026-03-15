package com.sharnya.dental.controller;

import com.sharnya.dental.repository.PatientRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;

@RestController
@RequestMapping("/api/reports")
@CrossOrigin(origins = "http://localhost:3000")
@RequiredArgsConstructor
public class ReportController {

    private final PatientRepository patientRepository;

    // Upload directory — stores inside project folder
    private static final String UPLOAD_DIR = "uploads/reports/";

    // ── Upload report for a patient ──────────────────────────────
    @PostMapping("/upload/{patientId}")
    public ResponseEntity<?> uploadReport(
            @PathVariable String patientId,
            @RequestParam("file") MultipartFile file) {

        try {
            // Create directory if not exists
            Path uploadPath = Paths.get(UPLOAD_DIR + patientId);
            Files.createDirectories(uploadPath);

            // Generate unique filename to avoid conflicts
            String originalName = file.getOriginalFilename();
            String uniqueName   = System.currentTimeMillis() + "_" + originalName;
            Path filePath = uploadPath.resolve(uniqueName);
            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

            // Save file reference in patient's uploadedReports list
            patientRepository.findById(patientId).ifPresent(patient -> {
                List<String> reports = patient.getUploadedReports();
                if (reports == null) reports = new ArrayList<>();
                reports.add(uniqueName);
                patient.setUploadedReports(reports);
                patientRepository.save(patient);
            });

            return ResponseEntity.ok(Map.of(
                "message",  "Report uploaded successfully",
                "fileName", uniqueName,
                "originalName", originalName
            ));

        } catch (IOException e) {
            return ResponseEntity.status(500)
                .body(Map.of("error", "Failed to upload: " + e.getMessage()));
        }
    }

    // ── Get list of reports for a patient ───────────────────────
    @GetMapping("/list/{patientId}")
    public ResponseEntity<?> getReports(@PathVariable String patientId) {
        return patientRepository.findById(patientId).map(patient -> {
            List<String> fileNames = patient.getUploadedReports();
            if (fileNames == null) fileNames = new ArrayList<>();

            List<Map<String, String>> reports = new ArrayList<>();
            for (String fileName : fileNames) {
                Path filePath = Paths.get(UPLOAD_DIR + patientId + "/" + fileName);
                if (Files.exists(filePath)) {
                    // Extract original name (remove timestamp prefix)
                    String displayName = fileName.contains("_")
                        ? fileName.substring(fileName.indexOf("_") + 1)
                        : fileName;

                    // Detect file type
                    String type = "file";
                    String lower = fileName.toLowerCase();
                    if (lower.endsWith(".pdf"))  type = "pdf";
                    else if (lower.endsWith(".jpg") || lower.endsWith(".jpeg") || lower.endsWith(".png") || lower.endsWith(".webp")) type = "image";

                    reports.add(Map.of(
                        "fileName",    fileName,
                        "displayName", displayName,
                        "type",        type,
                        "url",         "/api/reports/view/" + patientId + "/" + fileName
                    ));
                }
            }
            return ResponseEntity.ok(reports);
        }).orElse(ResponseEntity.notFound().build());
    }

    // ── View / Download a report ────────────────────────────────
    @GetMapping("/view/{patientId}/{fileName}")
    public ResponseEntity<Resource> viewReport(
            @PathVariable String patientId,
            @PathVariable String fileName) {

        try {
            Path filePath = Paths.get(UPLOAD_DIR + patientId + "/" + fileName);
            if (!Files.exists(filePath)) {
                return ResponseEntity.notFound().build();
            }

            Resource resource = new FileSystemResource(filePath.toFile());
            String contentType = Files.probeContentType(filePath);
            if (contentType == null) contentType = "application/octet-stream";

            return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + fileName + "\"")
                .body(resource);

        } catch (IOException e) {
            return ResponseEntity.status(500).build();
        }
    }

    // ── Delete a report ─────────────────────────────────────────
    @DeleteMapping("/delete/{patientId}/{fileName}")
    public ResponseEntity<?> deleteReport(
            @PathVariable String patientId,
            @PathVariable String fileName) {

        try {
            // Delete file from disk
            Path filePath = Paths.get(UPLOAD_DIR + patientId + "/" + fileName);
            Files.deleteIfExists(filePath);

            // Remove from patient's report list
            patientRepository.findById(patientId).ifPresent(patient -> {
                List<String> reports = patient.getUploadedReports();
                if (reports != null) {
                    reports.remove(fileName);
                    patient.setUploadedReports(reports);
                    patientRepository.save(patient);
                }
            });

            return ResponseEntity.ok(Map.of("message", "Report deleted successfully"));

        } catch (IOException e) {
            return ResponseEntity.status(500)
                .body(Map.of("error", "Failed to delete: " + e.getMessage()));
        }
    }
}