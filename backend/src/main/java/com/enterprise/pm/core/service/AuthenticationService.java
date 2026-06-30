package com.enterprise.pm.core.service;

import com.enterprise.pm.core.domain.User;
import com.enterprise.pm.core.repository.UserRepository;
import com.enterprise.pm.infrastructure.security.JwtTokenService;
import com.enterprise.pm.infrastructure.web.dto.AuthRequest;
import com.enterprise.pm.infrastructure.web.dto.AuthResponse;
import com.enterprise.pm.infrastructure.web.dto.RefreshTokenRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthenticationService {

    private final UserRepository userRepository;
    private final JwtTokenService jwtTokenService;
    private final AuthenticationManager authenticationManager;

    public AuthResponse authenticate(AuthRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.email(),
                        request.password()
                )
        );

        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new UsernameNotFoundException("Utilisateur non trouvé"));

        String accessToken = jwtTokenService.generateToken(user);
        String refreshToken = jwtTokenService.generateRefreshToken(user);

        return new AuthResponse(
                accessToken,
                refreshToken,
                user.getEmail(),
                user.getRole(),
                user.getFirstName(),
                user.getLastName()
        );
    }

    public AuthResponse refreshToken(RefreshTokenRequest request) {
        String refreshToken = request.refreshToken();
        String userEmail = jwtTokenService.extractUsername(refreshToken);

        if (userEmail == null) {
            throw new BadCredentialsException("Token de rafraîchissement invalide");
        }

        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new UsernameNotFoundException("Utilisateur non trouvé"));

        if (!jwtTokenService.isTokenValid(refreshToken, user)) {
            throw new BadCredentialsException("Token de rafraîchissement expiré ou invalide");
        }

        String newAccessToken = jwtTokenService.generateToken(user);
        // On conserve le même refresh token ou on en génère un nouveau
        String newRefreshToken = jwtTokenService.generateRefreshToken(user);

        return new AuthResponse(
                newAccessToken,
                newRefreshToken,
                user.getEmail(),
                user.getRole(),
                user.getFirstName(),
                user.getLastName()
        );
    }
}
