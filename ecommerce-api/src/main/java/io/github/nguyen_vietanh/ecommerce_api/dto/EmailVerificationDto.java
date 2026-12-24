package io.github.nguyen_vietanh.ecommerce_api.dto;

import jakarta.validation.constraints.NotBlank;

public record EmailVerificationDto(

    @NotBlank(message = "email verification token must not be blank")
    String token) {
    
}
