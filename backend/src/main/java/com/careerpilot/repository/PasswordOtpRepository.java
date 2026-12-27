package com.careerpilot.repository;

import com.careerpilot.entity.PasswordOtpEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface PasswordOtpRepository extends JpaRepository<PasswordOtpEntity, Long> {
    Optional<PasswordOtpEntity> findTopByEmailIgnoreCaseAndPurposeAndUsedFalseOrderByCreatedAtDesc(
            String email, String purpose);
    void deleteByEmailIgnoreCaseAndPurpose(String email, String purpose);
}
