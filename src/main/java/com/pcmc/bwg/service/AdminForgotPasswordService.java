package com.pcmc.bwg.service;

import com.pcmc.bwg.config.OtpProperties;
import com.pcmc.bwg.dto.auth.AdminForgotPasswordResetRequest;
import com.pcmc.bwg.dto.otp.OtpResponse;
import com.pcmc.bwg.entity.Admin;
import com.pcmc.bwg.entity.AdminPasswordResetOtp;
import com.pcmc.bwg.exception.BadRequestException;
import com.pcmc.bwg.exception.ResourceNotFoundException;
import com.pcmc.bwg.repository.AdminPasswordResetOtpRepository;
import com.pcmc.bwg.repository.AdminRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;

@Service
public class AdminForgotPasswordService {

    private static final Logger log = LoggerFactory.getLogger(AdminForgotPasswordService.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final OtpProperties otpProperties;
    private final AdminRepository adminRepository;
    private final AdminPasswordResetOtpRepository otpRepository;
    private final PasswordEncoder passwordEncoder;
    private final SmsService smsService;

    public AdminForgotPasswordService(OtpProperties otpProperties, AdminRepository adminRepository,
                                       AdminPasswordResetOtpRepository otpRepository,
                                       PasswordEncoder passwordEncoder, SmsService smsService) {
        this.otpProperties = otpProperties;
        this.adminRepository = adminRepository;
        this.otpRepository = otpRepository;
        this.passwordEncoder = passwordEncoder;
        this.smsService = smsService;
    }

    @Transactional
    public OtpResponse sendOtp(String fullName, String email, String mobileNo) {
        log.info("START sendOtp mobileNo={}", mobileNo);
        try {
            Admin admin = findMatchingAdmin(fullName, email, mobileNo);

            var existing = otpRepository.findFirstByAdminIdOrderByCreatedAtDesc(admin.getId())
                    .filter(r -> !r.isVerified());
            String otp;
            if (existing.isPresent()) {
                otp = issueOtp(existing.get(), true);
            } else {
                AdminPasswordResetOtp record = new AdminPasswordResetOtp();
                record.setAdmin(admin);
                record.setAttemptCount(0);
                record.setResendCount(0);
                record.setVerified(false);
                otp = issueOtp(record, false);
            }

            log.info("SUCCESS sendOtp mobileNo={} adminId={}", mobileNo, admin.getId());
            return new OtpResponse("OTP sent successfully", otpProperties.getExpiryMinutes(), otpInResponse(otp));
        } catch (RuntimeException ex) {
            log.error("ERROR sendOtp mobileNo={} - {}", mobileNo, ex.getMessage(), ex);
            throw ex;
        }
    }

    @Transactional
    public OtpResponse resendOtp(String mobileNo) {
        log.info("START resendOtp mobileNo={}", mobileNo);
        try {
            Admin admin = findAdminByMobile(mobileNo);
            AdminPasswordResetOtp record = otpRepository.findFirstByAdminIdOrderByCreatedAtDesc(admin.getId())
                    .filter(r -> !r.isVerified())
                    .orElseThrow(() -> new BadRequestException("No OTP request found. Use send-otp first"));

            String otp = issueOtp(record, true);

            log.info("SUCCESS resendOtp mobileNo={} adminId={}", mobileNo, admin.getId());
            return new OtpResponse("OTP resent successfully", otpProperties.getExpiryMinutes(), otpInResponse(otp));
        } catch (RuntimeException ex) {
            log.error("ERROR resendOtp mobileNo={} - {}", mobileNo, ex.getMessage(), ex);
            throw ex;
        }
    }

    @Transactional
    public void resetPassword(AdminForgotPasswordResetRequest request) {
        log.info("START resetPassword mobileNo={}", request.getMobileNo());
        try {
            if (!request.getNewPassword().equals(request.getConfirmPassword())) {
                throw new BadRequestException("newPassword and confirmPassword do not match");
            }

            Admin admin = findAdminByMobile(request.getMobileNo());
            AdminPasswordResetOtp record = otpRepository.findFirstByAdminIdOrderByCreatedAtDesc(admin.getId())
                    .filter(r -> !r.isVerified())
                    .orElseThrow(() -> new BadRequestException("No OTP request found. Use send-otp first"));

            if (record.getExpiresAt().isBefore(LocalDateTime.now())) {
                throw new BadRequestException("OTP has expired. Please request a new one");
            }
            if (record.getAttemptCount() >= otpProperties.getMaxAttempts()) {
                throw new BadRequestException("Maximum verification attempts exceeded. Please request a new OTP");
            }
            if (!passwordEncoder.matches(request.getOtp(), record.getOtpHash())) {
                record.setAttemptCount(record.getAttemptCount() + 1);
                otpRepository.save(record);
                int remaining = otpProperties.getMaxAttempts() - record.getAttemptCount();
                throw new BadRequestException("Invalid OTP. " + Math.max(remaining, 0) + " attempt(s) remaining");
            }

            record.setVerified(true);
            otpRepository.save(record);

            admin.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
            adminRepository.save(admin);

            log.info("Admin password reset via OTP, adminId: {}", admin.getId());
            log.info("SUCCESS resetPassword mobileNo={}", request.getMobileNo());
        } catch (RuntimeException ex) {
            log.error("ERROR resetPassword mobileNo={} - {}", request.getMobileNo(), ex.getMessage(), ex);
            throw ex;
        }
    }

    private Admin findMatchingAdmin(String fullName, String email, String mobileNo) {
        return adminRepository
                .findByFullNameIgnoreCaseAndEmailIgnoreCaseAndMobileNo(fullName.trim(), email.trim(), mobileNo.trim())
                .filter(Admin::isActive)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No admin account found matching the given name, email and mobile number"));
    }

    private Admin findAdminByMobile(String mobileNo) {
        return adminRepository.findByMobileNo(mobileNo)
                .orElseThrow(() -> new ResourceNotFoundException("No admin found with mobileNo " + mobileNo));
    }

    /**
     * Mirrors OtpService#issueOtp: enforces the cooldown/max-resend limits
     * whenever a record already existed, so send-otp's reuse path and
     * resend-otp can't be used to bypass each other's limits.
     */
    private String issueOtp(AdminPasswordResetOtp record, boolean enforceResendRules) {
        Long adminId = record.getAdmin().getId();
        if (enforceResendRules) {
            long secondsSinceLastSend = Duration.between(record.getLastSentAt(), LocalDateTime.now()).getSeconds();
            if (secondsSinceLastSend < otpProperties.getResendCooldownSeconds()) {
                long wait = otpProperties.getResendCooldownSeconds() - secondsSinceLastSend;
                throw new BadRequestException("Please wait " + wait + " seconds before requesting another OTP");
            }
            if (record.getResendCount() >= otpProperties.getMaxResend()) {
                throw new BadRequestException("Maximum OTP resend attempts reached");
            }
            record.setResendCount(record.getResendCount() + 1);
        }

        String otp = generateOtp();
        record.setOtpHash(passwordEncoder.encode(otp));
        record.setExpiresAt(LocalDateTime.now().plusMinutes(otpProperties.getExpiryMinutes()));
        record.setLastSentAt(LocalDateTime.now());
        record.setAttemptCount(0);
        otpRepository.save(record);

        smsService.sendOtp(record.getAdmin().getMobileNo(), otp);
        log.info("Admin password-reset OTP issued for adminId: {}, resendCount: {}", adminId, record.getResendCount());
        return otp;
    }

    private String otpInResponse(String otp) {
        return otpProperties.isIncludeOtpInResponse() ? otp : null;
    }

    private String generateOtp() {
        int length = otpProperties.getLength();
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(RANDOM.nextInt(10));
        }
        return sb.toString();
    }
}
