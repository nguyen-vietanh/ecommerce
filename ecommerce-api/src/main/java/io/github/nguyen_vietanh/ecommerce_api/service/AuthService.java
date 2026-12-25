package io.github.nguyen_vietanh.ecommerce_api.service;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import io.github.nguyen_vietanh.ecommerce_api.dto.TokenDto;
import io.github.nguyen_vietanh.ecommerce_api.dto.UserDto;
import io.github.nguyen_vietanh.ecommerce_api.entity.RefreshToken;
import io.github.nguyen_vietanh.ecommerce_api.repository.RefreshTokenRepository;
import io.github.nguyen_vietanh.ecommerce_api.repository.UserRepository;
import io.github.nguyen_vietanh.ecommerce_api.util.OpaqueTokenUtil;
import lombok.AccessLevel;
import lombok.RequiredArgsConstructor;
import lombok.experimental.FieldDefaults;

@Service
@RequiredArgsConstructor
@FieldDefaults(level = AccessLevel.PRIVATE, makeFinal = true)
public class AuthService {

    Clock clock;
    JwtEncoder jwtEncoder;
    UserRepository userRepository;
    AuthenticationManager authenticationManager;
    RefreshTokenRepository refreshTokenRepository;

    public TokenDto login(UserDto userDto) {
        Authentication authentication = authenticationManager
            .authenticate(UsernamePasswordAuthenticationToken.unauthenticated(userDto.email(), userDto.password()));

        Instant now = Instant.now(clock);
        JwtClaimsSet claims = JwtClaimsSet.builder()
            .issuer("ecommerce-api")
            .issuedAt(now)
            .expiresAt(now.plus(15, ChronoUnit.MINUTES))
            .subject(authentication.getName())
            .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String accessToken = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();

        String refreshToken = OpaqueTokenUtil.generateRawToken();
        refreshTokenRepository.save(RefreshToken.builder()
            .tokenHash(OpaqueTokenUtil.hash(refreshToken))
            .familyId(UUID.randomUUID())
            .expiresAt(Instant.now(clock).plus(7, ChronoUnit.DAYS))
            .user(userRepository.findByEmail(authentication.getName()).get())
            .build());

        return new TokenDto(accessToken, refreshToken);
    }
}