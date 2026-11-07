package edu.augustana.nextup.controller;

import edu.augustana.nextup.dto.AuthResponseDto;
import edu.augustana.nextup.dto.OtpRequestDto;
import edu.augustana.nextup.dto.OtpVerifyDto;
import edu.augustana.nextup.model.User;
import edu.augustana.nextup.repository.UserRepository;
import edu.augustana.nextup.service.EmailService;
import edu.augustana.nextup.service.JwtService;
import edu.augustana.nextup.service.OtpService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final OtpService otpService;
    private final EmailService emailService;
    private final JwtService jwtService;
    private final UserRepository userRepository;

    public AuthController(OtpService otpService, EmailService emailService,
                           JwtService jwtService, UserRepository userRepository) {
        this.otpService = otpService;
        this.emailService = emailService;
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    @PostMapping("/request-otp")
    public synchronized ResponseEntity<?> requestOtp(@Valid @RequestBody OtpRequestDto body) {
        if (!otpService.isAllowedEmail(body.getEmail())) {
            return ResponseEntity.badRequest().body(Map.of("message", "Please use your @augustana.edu email address."));
        }
        String code = otpService.generateAndStoreOtp(body.getEmail());
        emailService.sendOtpEmail(body.getEmail(), code);
        return ResponseEntity.ok(Map.of("message", "OTP sent. Check your school email."));
    }

    @PostMapping("/verify-otp")
    public synchronized ResponseEntity<?> verifyOtp(@Valid @RequestBody OtpVerifyDto body) {
        if (!otpService.consumeIfValid(body.getEmail(), body.getOtp())) {
            return ResponseEntity.status(401).body(Map.of("message", "Invalid or expired code."));
        }

        User user = userRepository.findByEmail(body.getEmail().toLowerCase())
                .orElseGet(() -> {
                    User newUser = new User();
                    newUser.setEmail(body.getEmail().toLowerCase());
                    newUser.setCreatedAt(Instant.now());
                    return userRepository.save(newUser);
                });

        String token = jwtService.generateToken(user.getId());
        return ResponseEntity.ok(new AuthResponseDto(token, user));
    }
}
