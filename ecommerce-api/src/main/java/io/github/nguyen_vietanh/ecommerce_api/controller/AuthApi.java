package io.github.nguyen_vietanh.ecommerce_api.controller;

import org.springframework.http.ResponseEntity;

import io.github.nguyen_vietanh.ecommerce_api.dto.UserDto;

public interface AuthApi {
    
    ResponseEntity<Void> login(UserDto userDto);
}
