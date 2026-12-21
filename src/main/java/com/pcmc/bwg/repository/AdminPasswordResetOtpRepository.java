package com.pcmc.bwg.repository;

import com.pcmc.bwg.entity.AdminPasswordResetOtp;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AdminPasswordResetOtpRepository extends JpaRepository<AdminPasswordResetOtp, Long> {

    Optional<AdminPasswordResetOtp> findFirstByAdminIdOrderByCreatedAtDesc(Long adminId);
}
