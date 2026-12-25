package io.github.nguyen_vietanh.ecommerce_api.service;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import io.github.nguyen_vietanh.ecommerce_api.repository.UserRepository;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class JdbcUserDetailsService implements UserDetailsService {
    
    UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        return userRepository.findByEmail(username)
            .map(user -> User.withUsername(user.getEmail())
                .password(user.getPasswordHash())
                .disabled(!user.isEmailVerified())
                .build())
            .orElseThrow(() -> new UsernameNotFoundException("user not found"));   
    }
}
