package io.github.nguyen_vietanh.ecommerce_api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

import io.github.nguyen_vietanh.ecommerce_api.dto.TokenDto;
import io.github.nguyen_vietanh.ecommerce_api.dto.UserDto;
import io.github.nguyen_vietanh.ecommerce_api.entity.RefreshToken;
import io.github.nguyen_vietanh.ecommerce_api.entity.User;
import io.github.nguyen_vietanh.ecommerce_api.repository.RefreshTokenRepository;
import io.github.nguyen_vietanh.ecommerce_api.repository.UserRepository;
import io.github.nguyen_vietanh.ecommerce_api.util.OpaqueTokenUtil;

@ExtendWith(MockitoExtension.class)
public class AuthServiceTests {

    static final Clock CLOCK = Clock.fixed(Instant.parse("2026-01-01T00:00:00Z"), ZoneOffset.UTC);

    @Mock
    JwtEncoder jwtEncoder;

    @Mock
    UserRepository userRepository;

    @Mock
    AuthenticationManager authenticationManager;

    @Mock
    RefreshTokenRepository refreshTokenRepository;

    AuthService authService;

    @BeforeEach
    void createAuthService() {
        authService = new AuthService(CLOCK, jwtEncoder, userRepository, authenticationManager, refreshTokenRepository);
    }

    @Test
    void login_returnsTokensAndSavesRefreshToken_whenCredentialsAreValid() {
        UserDto userDto = new UserDto("new@email.com", "raw-password");
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
            .thenReturn(UsernamePasswordAuthenticationToken.authenticated(userDto.email(), null, null));
        Instant now = Instant.now(CLOCK);
        when(jwtEncoder.encode(any(JwtEncoderParameters.class))).thenReturn(Jwt.withTokenValue("access-token-value")
            .header("alg", "HS256")
            .issuer("ecommerce-api")
            .issuedAt(now)
            .expiresAt(now.plus(15, ChronoUnit.MINUTES))
            .subject(userDto.email())
            .build());
        when(userRepository.findByEmail(any(String.class))).thenReturn(Optional.of(User.builder()
            .email(userDto.email())
            .passwordHash("hashed-password")
            .emailVerified(true)
            .build()));
        ArgumentCaptor<JwtEncoderParameters> jepArgumentCaptor = ArgumentCaptor.forClass(JwtEncoderParameters.class);
        ArgumentCaptor<RefreshToken> rtArgumentCaptor = ArgumentCaptor.forClass(RefreshToken.class);

        TokenDto tokenDto = authService.login(userDto);

        verify(jwtEncoder).encode(jepArgumentCaptor.capture());
        JwtClaimsSet jwtClaimSet = jepArgumentCaptor.getValue().getClaims();
        JwsHeader jwsHeader = jepArgumentCaptor.getValue().getJwsHeader();
        assertThat(jwsHeader.getAlgorithm().getName()).isEqualTo("HS256");
        assertThat(jwtClaimSet.getSubject()).isEqualTo(userDto.email());
        assertThat(jwtClaimSet.getClaimAsString("iss")).isEqualTo("ecommerce-api");
        assertThat(jwtClaimSet.getIssuedAt()).isEqualTo(now);
        assertThat(jwtClaimSet.getExpiresAt()).isEqualTo(now.plus(15, ChronoUnit.MINUTES));
        assertThat(tokenDto.accessToken()).isEqualTo("access-token-value");

        verify(refreshTokenRepository, times(1)).save(rtArgumentCaptor.capture());
        RefreshToken capturedRefreshToken = rtArgumentCaptor.getValue();
        assertThat(OpaqueTokenUtil.hash(tokenDto.refreshToken())).isEqualTo(capturedRefreshToken.getTokenHash());
        assertThat(capturedRefreshToken.getExpiresAt()).isEqualTo(Instant.parse("2026-01-08T00:00:00Z"));
        assertThat(capturedRefreshToken.getUser().getEmail()).isEqualTo(userDto.email());
    }

    @Test
    void login_throwsBadCredentialsAndIssuesNoTokens_whenCredentialsAreInvalid() {
        UserDto userDto = new UserDto("new@email.com", "raw-password");
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
            .thenThrow(new BadCredentialsException("Bad credentials"));

        assertThatThrownBy(() -> authService.login(userDto))
            .isInstanceOf(BadCredentialsException.class);

        verifyNoInteractions(jwtEncoder, refreshTokenRepository);
    }

    @Test
    void login_throwsDisabledExceptionAndIssuesNoTokens_whenUserIsDisabled() {
        UserDto userDto = new UserDto("new@email.com", "raw-password");
        when(authenticationManager.authenticate(any(UsernamePasswordAuthenticationToken.class)))
            .thenThrow(new DisabledException("User is disabled"));

        assertThatThrownBy(() -> authService.login(userDto))
            .isInstanceOf(DisabledException.class);

        verifyNoInteractions(jwtEncoder, refreshTokenRepository);
    }
}
