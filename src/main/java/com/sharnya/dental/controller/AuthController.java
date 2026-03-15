package com.sharnya.dental.controller;

import com.sharnya.dental.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final JwtUtil jwtUtil;

    // Doctor credentials — hardcoded for single doctor app
    private static final String DOCTOR_USERNAME = "Shantanu";
    private static final String DOCTOR_PASSWORD = "shantanu@123";

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> request) {
        String username = request.get("username");
        String password = request.get("password");

        if (DOCTOR_USERNAME.equals(username) && DOCTOR_PASSWORD.equals(password)) {
            String token = jwtUtil.generateToken(username);
            return ResponseEntity.ok(Map.of(
                "token", token,
                "username", username,
                "doctorName", "Dr. Shantanu Sasne",
                "clinicName", "Sharnya Smile Care",
                "message", "Login successful"
            ));
        }
        return ResponseEntity.status(401)
            .body(Map.of("error", "Invalid username or password"));
    }
}