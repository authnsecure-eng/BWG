package com.pcmc.bwg.repository;

import com.pcmc.bwg.entity.Admin;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AdminRepository extends JpaRepository<Admin, Long> {

    Optional<Admin> findByUsername(String username);

    boolean existsByUsername(String username);

    Optional<Admin> findByMobileNo(String mobileNo);

    Optional<Admin> findByFullNameIgnoreCaseAndEmailIgnoreCaseAndMobileNo(
            String fullName, String email, String mobileNo);
}
