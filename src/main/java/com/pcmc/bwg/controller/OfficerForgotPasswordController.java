package com.pcmc.bwg.controller;

import com.pcmc.bwg.dto.auth.OfficerForgotPasswordResendOtpRequest;
import com.pcmc.bwg.dto.auth.OfficerForgotPasswordResetRequest;
import com.pcmc.bwg.dto.auth.OfficerForgotPasswordSendOtpRequest;
import com.pcmc.bwg.dto.otp.OtpResponse;
import com.pcmc.bwg.service.OfficerForgotPasswordService;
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
@RequestMapping("/api/auth/user/forgot-password")
public class OfficerForgotPasswordController {

    private static final Logger log = LoggerFactory.getLogger(OfficerForgotPasswordController.class);

    private final OfficerForgotPasswordService officerForgotPasswordService;

    public OfficerForgotPasswordController(OfficerForgotPasswordService officerForgotPasswordService) {
        this.officerForgotPasswordService = officerForgotPasswordService;
    }

    @PostMapping("/send-otp")
    public ResponseEntity<OtpResponse> sendOtp(@Valid @RequestBody OfficerForgotPasswordSendOtpRequest request) {
        log.info("START sendOtp mobileNo={}", request.getMobileNo());
        try {
            ResponseEntity<OtpResponse> response = ResponseEntity.ok(officerForgotPasswordService.sendOtp(
                    request.getFullName(), request.getEmail(), request.getMobileNo()));
            log.info("SUCCESS sendOtp mobileNo={}", request.getMobileNo());
            return response;
        } catch (RuntimeException ex) {
            log.error("ERROR sendOtp mobileNo={} - {}", request.getMobileNo(), ex.getMessage(), ex);
            throw ex;
        }
    }

    @PostMapping("/resend-otp")
    public ResponseEntity<OtpResponse> resendOtp(@Valid @RequestBody OfficerForgotPasswordResendOtpRequest request) {
        log.info("START resendOtp mobileNo={}", request.getMobileNo());
        try {
            ResponseEntity<OtpResponse> response =
                    ResponseEntity.ok(officerForgotPasswordService.resendOtp(request.getMobileNo()));
            log.info("SUCCESS resendOtp mobileNo={}", request.getMobileNo());
            return response;
        } catch (RuntimeException ex) {
            log.error("ERROR resendOtp mobileNo={} - {}", request.getMobileNo(), ex.getMessage(), ex);
            throw ex;
        }
    }

    @PostMapping("/reset")
    public ResponseEntity<Map<String, String>> resetPassword(@Valid @RequestBody OfficerForgotPasswordResetRequest request) {
        log.info("START resetPassword mobileNo={}", request.getMobileNo());
        try {
            officerForgotPasswordService.resetPassword(request);
            log.info("SUCCESS resetPassword mobileNo={}", request.getMobileNo());
            return ResponseEntity.ok(Map.of("message", "Password reset successfully"));
        } catch (RuntimeException ex) {
            log.error("ERROR resetPassword mobileNo={} - {}", request.getMobileNo(), ex.getMessage(), ex);
            throw ex;
        }
    }
}
