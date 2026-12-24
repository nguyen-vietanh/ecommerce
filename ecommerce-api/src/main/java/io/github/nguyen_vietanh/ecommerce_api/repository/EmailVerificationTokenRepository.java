package io.github.nguyen_vietanh.ecommerce_api.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import io.github.nguyen_vietanh.ecommerce_api.entity.EmailVerificationToken;
import io.github.nguyen_vietanh.ecommerce_api.entity.User;

public interface EmailVerificationTokenRepository extends JpaRepository<EmailVerificationToken, Long> {
    
    Optional<EmailVerificationToken> findByTokenHash(String tokenHash);

    void deleteAllByUser(User user);
}
