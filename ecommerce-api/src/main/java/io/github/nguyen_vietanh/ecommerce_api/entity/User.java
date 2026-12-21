package io.github.nguyen_vietanh.ecommerce_api.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldDefaults;

@Entity
@Table(name = "users")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE)
public class User extends BaseEntity {
    
    @Column(nullable = false, unique = true, length = 255)
    String email;

    @Column(length = 255)
    String passwordHash;

    @Builder.Default
    @Column(nullable = false)
    boolean emailVerified = false;
}
