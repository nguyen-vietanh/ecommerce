package io.github.nguyen_vietanh.ecommerce_api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UserDto(

    @NotBlank(message = "email must not be blank")
    @Email(message = "invalid email format")
    String email,

    @NotNull(message = "password must not be null")
    @Size(min = 8, max = 16, message = "password length must be between {min} and {max}")
    @Pattern(regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*[0-9])(?=.*[^a-zA-Z0-9]).+$", message = "password must have lowercase, uppercase, digit, special character")
    String password) {
    
    public UserDto {
        email = email == null ? null : email.trim().toLowerCase();
    }
}
