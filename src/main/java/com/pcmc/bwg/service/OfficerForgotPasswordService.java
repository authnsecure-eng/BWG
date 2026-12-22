package com.pcmc.bwg.service;

import com.pcmc.bwg.config.OtpProperties;
import com.pcmc.bwg.dto.auth.OfficerForgotPasswordResetRequest;
import com.pcmc.bwg.dto.otp.OtpResponse;
import com.pcmc.bwg.entity.AppUser;
import com.pcmc.bwg.entity.OtpVerification;
import com.pcmc.bwg.entity.enums.OtpPurpose;
import com.pcmc.bwg.exception.BadRequestException;
import com.pcmc.bwg.exception.ResourceNotFoundException;
import com.pcmc.bwg.repository.AppUserRepository;
import com.pcmc.bwg.repository.OtpVerificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;

@Service
public class OfficerForgotPasswordService {

    private static final Logger log = LoggerFactory.getLogger(OfficerForgotPasswordService.class);
    private static final SecureRandom RANDOM = new SecureRandom();

    private final OtpProperties otpProperties;
    private final AppUserRepository appUserRepository;
    private final OtpVerificationRepository otpVerificationRepository;
    private final PasswordEncoder passwordEncoder;
    private final SmsService smsService;

    public OfficerForgotPasswordService(OtpProperties otpProperties, AppUserRepository appUserRepository,
                                         OtpVerificationRepository otpVerificationRepository,
                                         PasswordEncoder passwordEncoder, SmsService smsService) {
        this.otpProperties = otpProperties;
        this.appUserRepository = appUserRepository;
        this.otpVerificationRepository = otpVerificationRepository;
        this.passwordEncoder = passwordEncoder;
        this.smsService = smsService;
    }

    @Transactional
    public OtpResponse sendOtp(String fullName, String email, String mobileNo) {
        log.info("START sendOtp mobileNo={}", mobileNo);
        try {
            AppUser user = findMatchingOfficer(fullName, email, mobileNo);

            var existing = otpVerificationRepository
                    .findFirstByUserIdAndPurposeOrderByCreatedAtDesc(user.getId(), OtpPurpose.PASSWORD_RESET)
                    .filter(r -> !r.isVerified());
            String otp;
            if (existing.isPresent()) {
                otp = issueOtp(existing.get(), true);
            } else {
                OtpVerification record = new OtpVerification();
                record.setUser(user);
                record.setPurpose(OtpPurpose.PASSWORD_RESET);
                record.setAttemptCount(0);
                record.setResendCount(0);
                record.setVerified(false);
                otp = issueOtp(record, false);
            }

            log.info("SUCCESS sendOtp mobileNo={} userId={}", mobileNo, user.getId());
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
            AppUser user = findOfficerByMobile(mobileNo);
            OtpVerification record = otpVerificationRepository
                    .findFirstByUserIdAndPurposeOrderByCreatedAtDesc(user.getId(), OtpPurpose.PASSWORD_RESET)
                    .filter(r -> !r.isVerified())
                    .orElseThrow(() -> new BadRequestException("No OTP request found. Use send-otp first"));

            String otp = issueOtp(record, true);

            log.info("SUCCESS resendOtp mobileNo={} userId={}", mobileNo, user.getId());
            return new OtpResponse("OTP resent successfully", otpProperties.getExpiryMinutes(), otpInResponse(otp));
        } catch (RuntimeException ex) {
            log.error("ERROR resendOtp mobileNo={} - {}", mobileNo, ex.getMessage(), ex);
            throw ex;
        }
    }

    @Transactional
    public void resetPassword(OfficerForgotPasswordResetRequest request) {
        log.info("START resetPassword mobileNo={}", request.getMobileNo());
        try {
            if (!request.getNewPassword().equals(request.getConfirmPassword())) {
                throw new BadRequestException("newPassword and confirmPassword do not match");
            }

            AppUser user = findOfficerByMobile(request.getMobileNo());
            OtpVerification record = otpVerificationRepository
                    .findFirstByUserIdAndPurposeOrderByCreatedAtDesc(user.getId(), OtpPurpose.PASSWORD_RESET)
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
                otpVerificationRepository.save(record);
                int remaining = otpProperties.getMaxAttempts() - record.getAttemptCount();
                throw new BadRequestException("Invalid OTP. " + Math.max(remaining, 0) + " attempt(s) remaining");
            }

            record.setVerified(true);
            otpVerificationRepository.save(record);

            user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
            appUserRepository.save(user);

            log.info("Officer password reset via OTP, userId: {}", user.getId());
            log.info("SUCCESS resetPassword mobileNo={}", request.getMobileNo());
        } catch (RuntimeException ex) {
            log.error("ERROR resetPassword mobileNo={} - {}", request.getMobileNo(), ex.getMessage(), ex);
            throw ex;
        }
    }

    private AppUser findMatchingOfficer(String fullName, String email, String mobileNo) {
        return appUserRepository
                .findByFullNameIgnoreCaseAndEmailIgnoreCaseAndMobileNo(fullName.trim(), email.trim(), mobileNo.trim())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No officer account found matching the given name, email and mobile number"));
    }

    private AppUser findOfficerByMobile(String mobileNo) {
        return appUserRepository.findByMobileNo(mobileNo)
                .orElseThrow(() -> new ResourceNotFoundException("No officer found with mobileNo " + mobileNo));
    }

    private String issueOtp(OtpVerification record, boolean enforceResendRules) {
        Long userId = record.getUser().getId();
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
        otpVerificationRepository.save(record);

        smsService.sendOtp(record.getUser().getMobileNo(), otp);
        log.info("Officer password-reset OTP issued for userId: {}, resendCount: {}", userId, record.getResendCount());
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
