package io.github.nguyen_vietanh.ecommerce_api.entity;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

@Entity
@Table(name = "refresh_tokens")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class RefreshToken extends BaseEntity {

    @Column(nullable = false, unique = true)
    String tokenHash;

    @Column(nullable = false)
    UUID familyId;

    @Column(nullable = false)
    Instant expiresAt;

    Instant revokedAt;

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    User user;
}
