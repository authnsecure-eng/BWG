package com.pcmc.bwg.controller;

import com.pcmc.bwg.dto.auth.AdminForgotPasswordResendOtpRequest;
import com.pcmc.bwg.dto.auth.AdminForgotPasswordResetRequest;
import com.pcmc.bwg.dto.auth.AdminForgotPasswordSendOtpRequest;
import com.pcmc.bwg.dto.otp.OtpResponse;
import com.pcmc.bwg.service.AdminForgotPasswordService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth/admin/forgot-password")
public class AdminForgotPasswordController {

    private static final Logger log = LoggerFactory.getLogger(AdminForgotPasswordController.class);

    private final AdminForgotPasswordService adminForgotPasswordService;

    public AdminForgotPasswordController(AdminForgotPasswordService adminForgotPasswordService) {
        this.adminForgotPasswordService = adminForgotPasswordService;
    }

    @PostMapping("/send-otp")
    public ResponseEntity<OtpResponse> sendOtp(@Valid @RequestBody AdminForgotPasswordSendOtpRequest request) {
        log.info("START sendOtp mobileNo={}", request.getMobileNo());
        try {
            ResponseEntity<OtpResponse> response = ResponseEntity.ok(adminForgotPasswordService.sendOtp(
                    request.getFullName(), request.getEmail(), request.getMobileNo()));
            log.info("SUCCESS sendOtp mobileNo={}", request.getMobileNo());
            return response;
        } catch (RuntimeException ex) {
            log.error("ERROR sendOtp mobileNo={} - {}", request.getMobileNo(), ex.getMessage(), ex);
            throw ex;
        }
    }

    @PostMapping("/resend-otp")
    public ResponseEntity<OtpResponse> resendOtp(@Valid @RequestBody AdminForgotPasswordResendOtpRequest request) {
        log.info("START resendOtp mobileNo={}", request.getMobileNo());
        try {
            ResponseEntity<OtpResponse> response =
                    ResponseEntity.ok(adminForgotPasswordService.resendOtp(request.getMobileNo()));
            log.info("SUCCESS resendOtp mobileNo={}", request.getMobileNo());
            return response;
        } catch (RuntimeException ex) {
            log.error("ERROR resendOtp mobileNo={} - {}", request.getMobileNo(), ex.getMessage(), ex);
            throw ex;
        }
    }

    @PostMapping("/reset")
    public ResponseEntity<Map<String, String>> resetPassword(@Valid @RequestBody AdminForgotPasswordResetRequest request) {
        log.info("START resetPassword mobileNo={}", request.getMobileNo());
        try {
            adminForgotPasswordService.resetPassword(request);
            log.info("SUCCESS resetPassword mobileNo={}", request.getMobileNo());
            return ResponseEntity.ok(Map.of("message", "Password reset successfully"));
        } catch (RuntimeException ex) {
            log.error("ERROR resetPassword mobileNo={} - {}", request.getMobileNo(), ex.getMessage(), ex);
            throw ex;
        }
    }
}
