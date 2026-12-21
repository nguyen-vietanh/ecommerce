package io.github.nguyen_vietanh.ecommerce_api.event;

public record UserRegistrationEvent(String email, String emailVerificationToken) {
    
}
