package io.github.nguyen_vietanh.ecommerce_api.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import io.github.nguyen_vietanh.ecommerce_api.entity.RefreshToken;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {
    
}
