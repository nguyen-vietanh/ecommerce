package io.github.nguyen_vietanh.ecommerce_api.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import io.github.nguyen_vietanh.ecommerce_api.entity.EmailVerificationToken;

public interface EmailVerificationTokenRepository extends JpaRepository<EmailVerificationToken, Long> {
    
}
