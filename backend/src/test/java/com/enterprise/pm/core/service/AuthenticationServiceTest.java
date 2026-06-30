package com.enterprise.pm.core.service;

import com.enterprise.pm.core.domain.Role;
import com.enterprise.pm.core.domain.User;
import com.enterprise.pm.core.repository.UserRepository;
import com.enterprise.pm.infrastructure.security.JwtTokenService;
import com.enterprise.pm.infrastructure.web.dto.AuthRequest;
import com.enterprise.pm.infrastructure.web.dto.AuthResponse;
import com.enterprise.pm.infrastructure.web.dto.RefreshTokenRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthenticationServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private JwtTokenService jwtTokenService;

    @Mock
    private AuthenticationManager authenticationManager;

    @InjectMocks
    private AuthenticationService authenticationService;

    private User testUser;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id(1L)
                .email("test@enterprise.com")
                .passwordHash("hashedPassword")
                .firstName("Test")
                .lastName("User")
                .role(Role.EMPLOYEE)
                .active(true)
                .build();
    }

    @Test
    void authenticate_Success() {
        // Arrange
        AuthRequest request = new AuthRequest("test@enterprise.com", "password");
        when(userRepository.findByEmail("test@enterprise.com")).thenReturn(Optional.of(testUser));
        when(jwtTokenService.generateToken(testUser)).thenReturn("accessToken");
        when(jwtTokenService.generateRefreshToken(testUser)).thenReturn("refreshToken");

        // Act
        AuthResponse response = authenticationService.authenticate(request);

        // Assert
        assertNotNull(response);
        assertEquals("accessToken", response.accessToken());
        assertEquals("refreshToken", response.refreshToken());
        assertEquals("test@enterprise.com", response.email());
        assertEquals(Role.EMPLOYEE, response.role());
        verify(authenticationManager).authenticate(any(UsernamePasswordAuthenticationToken.class));
    }

    @Test
    void refreshToken_Success() {
        // Arrange
        RefreshTokenRequest request = new RefreshTokenRequest("validRefreshToken");
        when(jwtTokenService.extractUsername("validRefreshToken")).thenReturn("test@enterprise.com");
        when(userRepository.findByEmail("test@enterprise.com")).thenReturn(Optional.of(testUser));
        when(jwtTokenService.isTokenValid("validRefreshToken", testUser)).thenReturn(true);
        when(jwtTokenService.generateToken(testUser)).thenReturn("newAccessToken");
        when(jwtTokenService.generateRefreshToken(testUser)).thenReturn("newRefreshToken");

        // Act
        AuthResponse response = authenticationService.refreshToken(request);

        // Assert
        assertNotNull(response);
        assertEquals("newAccessToken", response.accessToken());
        assertEquals("newRefreshToken", response.refreshToken());
    }

    @Test
    void refreshToken_InvalidToken_ThrowsException() {
        // Arrange
        RefreshTokenRequest request = new RefreshTokenRequest("invalidRefreshToken");
        when(jwtTokenService.extractUsername("invalidRefreshToken")).thenReturn(null);

        // Act & Assert
        assertThrows(BadCredentialsException.class, () -> authenticationService.refreshToken(request));
    }
}
